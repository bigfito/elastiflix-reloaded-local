package com.bigfito.elastiflix.eval;

import co.elastic.clients.elasticsearch.core.MsearchRequest;
import co.elastic.clients.elasticsearch.core.MsearchResponse;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchItem;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchResponseItem;
import com.bigfito.elastiflix.core.model.Movie;
import com.bigfito.elastiflix.search.query.SearchMode;
import com.bigfito.elastiflix.search.query.SearchQuery;
import com.bigfito.elastiflix.search.strategy.HitReader;
import com.bigfito.elastiflix.search.strategy.HybridRequestBuilder;
import com.bigfito.elastiflix.search.strategy.QueryVector;
import com.bigfito.elastiflix.search.strategy.RankedHit;
import com.bigfito.elastiflix.search.strategy.RrfFusion;
import com.bigfito.elastiflix.search.transport.SearchTransport;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Evalúa una configuración híbrida ejecutando el mismo {@code _msearch} de dos partes que usa la
 * aplicación, fusionando con {@link RrfFusion} y calculando las métricas con {@link RankMetrics}.
 */
public final class HybridEvalRunner {

    private static final int LEXICAL = 0;
    private static final int VECTOR = 1;
    private static final int PARTS = 2;

    private final HybridRequestBuilder requests;
    private final SearchTransport transport;

    /**
     * Crea el evaluador híbrido respaldado por los componentes reales de búsqueda.
     *
     * @param requests  armador del {@code _msearch} híbrido de producción
     * @param transport transporte de búsqueda hacia Elasticsearch
     */
    public HybridEvalRunner(HybridRequestBuilder requests, SearchTransport transport) {
        this.requests = requests;
        this.transport = transport;
    }

    /**
     * Ejecuta las consultas híbridas contra el alias y calcula MRR@10, P@10, Recall@10 y nDCG@10.
     *
     * @param config    configuración híbrida ({@code rrf_*})
     * @param alias     alias del catálogo
     * @param judgments consultas con sus juicios
     * @param vectors   vectores de 1024 dimensiones por id de consulta
     * @return resultado con el mismo formato que {@code _rank_eval}
     */
    public ConfigResult evaluate(
            EvalConfig config, String alias, List<Judgment> judgments, Map<String, float[]> vectors) {
        if (config.mode() != SearchMode.HYBRID) {
            throw new IllegalArgumentException("Solo evalúa configuraciones híbridas: " + config.key());
        }
        Map<String, List<String>> rankedIds = new LinkedHashMap<>();
        for (Judgment judgment : judgments) {
            rankedIds.put(judgment.id(), fuseQuery(config, alias, judgment, vectors.get(judgment.id())));
        }
        return RankMetrics.evaluateAll(config, judgments, rankedIds);
    }

    private List<String> fuseQuery(EvalConfig config, String alias, Judgment judgment, float[] modelVector) {
        SearchQuery query = config.query(judgment.text());
        float[] projected = QueryVector.forField(modelVector, config.vectorField());
        MsearchRequest request = requests.build(alias, query, projected, EvalConfig.K);
        MsearchResponse<Movie> response = transport.msearch(request, Movie.class);
        List<MultiSearchResponseItem<Movie>> parts = response.responses();
        if (parts.size() != PARTS) {
            throw new IllegalStateException(
                    "El _msearch híbrido devolvió " + parts.size() + " partes en " + judgment.id());
        }
        List<RankedHit> lexical = HitReader.hits(part(parts.get(LEXICAL), judgment.id()));
        List<RankedHit> vector = HitReader.hits(part(parts.get(VECTOR), judgment.id()));
        List<RankedHit> fused = RrfFusion.fuse(lexical, vector, EvalConfig.K);
        return fused.stream().map(hit -> hit.movie().id()).toList();
    }

    private static MultiSearchItem<Movie> part(MultiSearchResponseItem<Movie> item, String queryId) {
        if (item.isFailure()) {
            throw new IllegalStateException(
                    "Falló una subbúsqueda del _msearch híbrido en " + queryId + ": " + item.failure());
        }
        return item.result();
    }
}
