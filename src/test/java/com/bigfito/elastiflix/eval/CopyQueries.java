package com.bigfito.elastiflix.eval;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.bigfito.elastiflix.core.model.Movie;
import com.bigfito.elastiflix.search.query.SearchMode;
import com.bigfito.elastiflix.search.query.SearchQuery;
import com.bigfito.elastiflix.search.strategy.FullTextRequestBuilder;
import com.bigfito.elastiflix.search.strategy.HitReader;
import com.bigfito.elastiflix.search.strategy.HybridRequestBuilder;
import com.bigfito.elastiflix.search.strategy.QueryVector;
import com.bigfito.elastiflix.search.strategy.RankedHit;
import com.bigfito.elastiflix.search.strategy.RrfFusion;
import com.bigfito.elastiflix.search.strategy.VectorRequestBuilder;
import com.bigfito.elastiflix.search.transport.SearchTransport;

import co.elastic.clients.elasticsearch.core.MsearchResponse;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchResponseItem;
import co.elastic.clients.elasticsearch.core.search.Hit;

/**
 * Evalúa una configuración contra una copia concreta del índice.
 */
public final class CopyQueries {

    private static final int LEXICAL_SIZE = 10;
    private static final int PARTS = 2;

    private final FullTextRequestBuilder fullText;
    private final VectorRequestBuilder vectors;
    private final HybridRequestBuilder hybrid;
    private final SearchTransport transport;

    /**
     * Crea el evaluador con los armadores de la aplicación.
     *
     * @param fullText  consulta léxica
     * @param vectors   consulta k-NN
     * @param hybrid    las dos búsquedas de la híbrida
     * @param transport quien llama a Elasticsearch
     */
    public CopyQueries(FullTextRequestBuilder fullText, VectorRequestBuilder vectors, HybridRequestBuilder hybrid,
            SearchTransport transport) {
        this.fullText = fullText;
        this.vectors = vectors;
        this.hybrid = hybrid;
        this.transport = transport;
    }

    /**
     * Mide las cuatro métricas de la configuración en esa copia.
     *
     * @param config     configuración
     * @param index      índice concreto
     * @param preference {@code _only_nodes:<nodo>}
     * @param judgments  consultas con juicios
     * @param models     vector de 1024 por id de consulta
     * @return métricas de {@link RankMetrics}
     */
    public ConfigResult evaluate(EvalConfig config, String index, String preference, List<Judgment> judgments,
            Map<String, float[]> models) {
        Map<String, List<String>> ranked = new LinkedHashMap<>();
        for (Judgment judgment : judgments) {
            ranked.put(judgment.id(), ids(config, index, preference, judgment, models.get(judgment.id())));
        }
        return RankMetrics.evaluateAll(config, judgments, ranked);
    }

    private List<String> ids(EvalConfig config, String index, String preference, Judgment judgment, float[] model) {
        if (config.mode() == SearchMode.HYBRID) {
            return fuse(config, index, preference, judgment, model);
        }
        return search(request(config, index, preference, judgment, model));
    }

    private SearchRequest request(EvalConfig config, String index, String preference, Judgment judgment,
            float[] model) {
        SearchQuery query = config.query(judgment.text());
        if (config.mode() == SearchMode.FULL_TEXT) {
            return fullText.build(index, query, preference, LEXICAL_SIZE);
        }
        return vectors.build(index, query, QueryVector.forField(model, config.vectorField()), preference,
                EvalConfig.K);
    }

    private List<String> fuse(EvalConfig config, String index, String preference, Judgment judgment, float[] model) {
        SearchQuery query = config.query(judgment.text());
        float[] projected = QueryVector.forField(model, config.vectorField());
        MsearchResponse<Movie> response = transport.msearch(
                hybrid.build(index, query, projected, preference, EvalConfig.K), Movie.class);
        List<MultiSearchResponseItem<Movie>> parts = response.responses();
        if (parts.size() != PARTS) {
            throw new IllegalStateException("El _msearch devolvió " + parts.size() + " partes");
        }
        List<RankedHit> lexical = HitReader.hits(part(parts.get(0)));
        List<RankedHit> vector = HitReader.hits(part(parts.get(1)));
        return RrfFusion.fuse(lexical, vector, EvalConfig.K).stream().map(hit -> hit.movie().id()).toList();
    }

    private List<String> search(SearchRequest request) {
        SearchResponse<Movie> response = transport.search(request, Movie.class);
        List<String> ids = new ArrayList<>();
        for (Hit<Movie> hit : response.hits().hits()) {
            ids.add(hit.id());
        }
        return ids;
    }

    private static co.elastic.clients.elasticsearch.core.msearch.MultiSearchItem<Movie> part(
            MultiSearchResponseItem<Movie> item) {
        if (item.isFailure()) {
            throw new IllegalStateException("Falló una subbúsqueda: " + item.failure());
        }
        return item.result();
    }
}
