package com.bigfito.elastiflix.search.strategy;

import java.util.List;
import java.util.Map;

import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.core.embedding.EmbeddingService;
import com.bigfito.elastiflix.core.error.ElasticsearchAccessException;
import com.bigfito.elastiflix.core.error.ElasticsearchDiagnostics;
import com.bigfito.elastiflix.core.error.ErrorCode;
import com.bigfito.elastiflix.core.model.Movie;
import com.bigfito.elastiflix.search.query.SearchMode;
import com.bigfito.elastiflix.search.query.SearchQuery;
import com.bigfito.elastiflix.search.transport.SearchTransport;

import co.elastic.clients.elasticsearch._types.ErrorResponse;
import co.elastic.clients.elasticsearch.core.MsearchResponse;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchItem;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchResponseItem;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Fusiona la lista léxica y la k-NN con RRF, y guarda el puesto de cada película en las dos.
 */
@Component
public class HybridSearchStrategy implements SearchStrategy {

    private static final Logger LOG = LoggerFactory.getLogger(HybridSearchStrategy.class);
    private static final int LEXICAL = 0;
    private static final int VECTOR = 1;
    private static final int PARTS = 2;

    private final EmbeddingService embeddings;
    private final HybridRequestBuilder requests;
    private final ScoreJoiner joiner;
    private final SearchTransport transport;
    private final ElastiflixProperties properties;

    /**
     * Crea la estrategia híbrida.
     *
     * @param embeddings servicio de embeddings de la consulta
     * @param requests   las dos partes del {@code _msearch}
     * @param joiner     quién copia BM25, similitud y posiciones
     * @param transport  quien llama a Elasticsearch
     * @param properties alias configurado; esta estrategia solo lo lee
     */
    public HybridSearchStrategy(EmbeddingService embeddings, HybridRequestBuilder requests, ScoreJoiner joiner,
            SearchTransport transport, ElastiflixProperties properties) {
        this.embeddings = embeddings;
        this.requests = requests;
        this.joiner = joiner;
        this.transport = transport;
        this.properties = properties;
    }

    @Override
    public SearchMode mode() {
        return SearchMode.HYBRID;
    }

    @Override
    public StrategyResult search(SearchQuery query) {
        float[] vector = vectorOf(query, null);
        List<RankedHit> joined = ranked(query, vector, query.knn().k());
        return new StrategyResult(joined, joined.size(), Map.of(), vector);
    }

    @Override
    public long foundWithoutFilters(SearchQuery query, float[] vector) {
        SearchQuery open = query.withoutFilters();
        return ranked(open, vectorOf(query, vector), 1).size();
    }

    private float[] vectorOf(SearchQuery query, float[] vector) {
        if (vector != null) {
            return vector;
        }
        return QueryVector.forField(embeddings.embedQuery(query.text()), query.knn().field());
    }

    private List<RankedHit> ranked(SearchQuery query, float[] vector, int size) {
        MsearchResponse<Movie> response = transport.msearch(
                requests.build(properties.index().alias(), query, vector, size), Movie.class);
        return join(query, response, size);
    }

    private List<RankedHit> join(SearchQuery query, MsearchResponse<Movie> response, int size) {
        List<MultiSearchResponseItem<Movie>> parts = response.responses();
        if (parts.size() != PARTS) {
            throw wrongParts(parts.size());
        }
        List<RankedHit> lexical = HitReader.hits(part(parts.get(LEXICAL)));
        List<RankedHit> vector = HitReader.hits(part(parts.get(VECTOR)));
        List<RankedHit> fused = RrfFusion.fuse(lexical, vector, size);
        return joiner.join(fused, lexical, vector, query.knn().k());
    }

    private MultiSearchItem<Movie> part(MultiSearchResponseItem<Movie> item) {
        if (item.isFailure()) {
            throw rejected(failureType(item.failure()), statusOf(item.failure()));
        }
        return item.result();
    }

    private static String failureType(ErrorResponse failure) {
        if (failure == null || failure.error() == null || failure.error().type() == null
                || failure.error().type().isBlank()) {
            return "desconocido";
        }
        return failure.error().type();
    }

    /** El código sale del estado del ítem, igual que en el resto del catálogo: un 5xx no es «corrige la petición». */
    private ElasticsearchAccessException rejected(String type, int status) {
        ErrorCode code = ElasticsearchDiagnostics.codeFor(status);
        LOG.error("{} en {} tipo={}", code.code(), properties.index().alias(), type);
        return new ElasticsearchAccessException(code);
    }

    /**
     * Elasticsearch respondió, pero no con las dos listas que se pidieron: no es un corte de red, así que no se
     * dice «No se pudo conectar» ({@code EFX-ES-001}) sino que la operación no se pudo completar ({@code EFX-ES-007}).
     */
    private ElasticsearchAccessException wrongParts(int received) {
        LOG.error("{} en {}: el _msearch devolvió {} partes y se esperaban {}",
                ErrorCode.ELASTICSEARCH_REJECTED.code(), properties.index().alias(), received, PARTS);
        return new ElasticsearchAccessException(ErrorCode.ELASTICSEARCH_REJECTED);
    }

    private static int statusOf(ErrorResponse failure) {
        return failure == null ? 0 : failure.status();
    }
}
