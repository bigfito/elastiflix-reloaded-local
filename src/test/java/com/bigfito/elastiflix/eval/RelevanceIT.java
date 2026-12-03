package com.bigfito.elastiflix.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import co.elastic.clients.json.JsonpMapper;
import co.elastic.clients.transport.rest5_client.low_level.Rest5Client;
import com.bigfito.elastiflix.core.catalog.CatalogIndex;
import com.bigfito.elastiflix.core.catalog.CatalogName;
import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.core.embedding.EmbeddingService;
import com.bigfito.elastiflix.search.query.SearchMode;
import com.bigfito.elastiflix.search.strategy.FullTextRequestBuilder;
import com.bigfito.elastiflix.search.strategy.HybridRequestBuilder;
import com.bigfito.elastiflix.search.strategy.VectorRequestBuilder;
import com.bigfito.elastiflix.search.transport.SearchTransport;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Harness de relevancia: mide cada configuración sobre {@code eval/judgments.jsonl} y falla si una métrica
 * baja de su mínimo en {@code eval/thresholds.json}.
 *
 * <p>Las configuraciones full-text y vectoriales se evalúan con {@code _rank_eval}; las híbridas ({@code rrf_*})
 * ejecutan el mismo {@code _msearch} de dos búsquedas de la aplicación, fusionan con {@code RrfFusion} y
 * calculan las métricas con {@link RankMetrics}. Solo lee: no crea ni borra índices. Escribe
 * {@code target/eval/report.md} y {@code target/eval/pending.jsonl}. Si el catálogo no tiene 6 899 películas,
 * la prueba se omite.</p>
 */
@SpringBootTest
class RelevanceIT {

    private static final Logger LOG = LoggerFactory.getLogger(RelevanceIT.class);
    private static final long CATALOG_COUNT = 6_899L;
    private static final double CROSS_CHECK_TOLERANCE = 0.001d;
    private static final Path OUTPUT = Path.of("target", "eval");

    private final EmbeddingService embeddings;
    private final RankEvalBodies bodies;
    private final RankEvalClient client;
    private final HybridEvalRunner hybridRunner;
    private final CatalogIndex catalog;
    private final ElastiflixProperties properties;

    /**
     * Spring no inyecta el constructor de una prueba si no lleva {@code @Autowired}.
     *
     * @param embeddings vector de cada consulta
     * @param fullText   petición full-text de la aplicación
     * @param vectors    petición k-NN de la aplicación
     * @param hybrid     petición híbrida de la aplicación
     * @param transport  transporte de búsqueda para ejecutar {@code _msearch}
     * @param mapper     mapper JSON del cliente de Elasticsearch
     * @param rest       cliente de bajo nivel para {@code _rank_eval}
     * @param catalog    conteo y alias, solo lectura
     * @param properties alias configurado
     */
    @Autowired
    RelevanceIT(EmbeddingService embeddings, FullTextRequestBuilder fullText, VectorRequestBuilder vectors,
            HybridRequestBuilder hybrid, SearchTransport transport, JsonpMapper mapper, Rest5Client rest,
            CatalogIndex catalog, ElastiflixProperties properties) {
        this.embeddings = embeddings;
        this.bodies = new RankEvalBodies(fullText, vectors, mapper);
        this.client = new RankEvalClient(rest);
        this.hybridRunner = new HybridEvalRunner(hybrid, transport);
        this.catalog = catalog;
        this.properties = properties;
    }

    @Test
    @DisplayName("cada configuración alcanza sus mínimos de relevancia")
    void shouldMeetTheRelevanceThresholds() throws IOException {
        // given
        String alias = properties.index().alias();
        String index = requireReferenceCatalog(alias);
        List<Judgment> judgments = JudgmentFile.read(JudgmentFile.DEFAULT);
        Map<String, float[]> vectors = embedQueries(judgments);

        // when
        List<ConfigResult> results = new ArrayList<>();
        for (EvalConfig config : EvalConfig.values()) {
            results.add(evaluate(config, alias, index, judgments, vectors));
        }
        int pending = write(alias, index, judgments, results);

        // then
        List<String> violations = Thresholds.read(Thresholds.DEFAULT).violations(results);
        LOG.info("Relevancia: {} configuraciones, {} películas sin calificar, informe en {}",
                results.size(), pending, OUTPUT.resolve("report.md").toAbsolutePath());
        assertThat(violations).as("métricas por debajo de eval/thresholds.json").isEmpty();
    }

    @Test
    @DisplayName("el cálculo en Java coincide con _rank_eval (< 0.001) en bm25_title y knn_plot_1024")
    void shouldMatchRankEvalMetricsInJavaForBm25AndKnn() {
        // given
        String alias = properties.index().alias();
        String index = requireReferenceCatalog(alias);
        List<Judgment> judgments = JudgmentFile.read(JudgmentFile.DEFAULT);
        Map<String, float[]> vectors = embedQueries(judgments);
        double maxConfigDiff = 0.0d;
        double maxQueryDiff = 0.0d;

        // when / then
        for (EvalConfig config : List.of(EvalConfig.BM25_TITLE, EvalConfig.KNN_1024)) {
            List<RankEvalClient.RatedRequest> requests = ratedRequests(config, alias, judgments, vectors);
            for (Metric metric : Metric.values()) {
                RankEvalResult esResult = client.evaluate(alias, index, requests, metric);
                Map<String, List<String>> hitIds = hitIdsOf(esResult);
                RankEvalResult javaResult = RankMetrics.evaluate(metric, judgments, hitIds);

                double configDiff = Math.abs(javaResult.score() - esResult.score());
                maxConfigDiff = Math.max(maxConfigDiff, configDiff);
                assertThat(javaResult.score())
                        .as("%s %s global", config.key(), metric.key())
                        .isCloseTo(esResult.score(), within(CROSS_CHECK_TOLERANCE));

                for (Judgment judgment : judgments) {
                    double esScore = esResult.queries().get(judgment.id()).score();
                    double javaScore = javaResult.queries().get(judgment.id()).score();
                    maxQueryDiff = Math.max(maxQueryDiff, Math.abs(javaScore - esScore));
                    assertThat(javaScore)
                            .as("%s %s consulta %s", config.key(), metric.key(), judgment.id())
                            .isCloseTo(esScore, within(CROSS_CHECK_TOLERANCE));
                }
            }
        }
        LOG.info("Prueba cruzada contra _rank_eval completada: diff global máx={}, diff consulta máx={}",
                maxConfigDiff, maxQueryDiff);
    }

    private String requireReferenceCatalog(String alias) {
        long counted = catalog.count(alias);
        Assumptions.assumeTrue(counted == CATALOG_COUNT, () ->
                "El catálogo cambió: se esperaban " + CATALOG_COUNT + " películas y hay " + counted);
        if (catalog.describe(alias) instanceof CatalogName.Alias(String name, String concrete)) {
            return concrete;
        }
        throw new IllegalStateException(alias + " no es un alias: los juicios necesitan el índice concreto");
    }

    private Map<String, float[]> embedQueries(List<Judgment> judgments) {
        Map<String, float[]> vectors = new LinkedHashMap<>();
        judgments.forEach(judgment -> vectors.put(judgment.id(), embeddings.embedQuery(judgment.text())));
        return vectors;
    }

    private ConfigResult evaluate(EvalConfig config, String alias, String index, List<Judgment> judgments,
            Map<String, float[]> vectors) {
        if (config.mode() == SearchMode.HYBRID) {
            return hybridRunner.evaluate(config, alias, judgments, vectors);
        }
        List<RankEvalClient.RatedRequest> requests = ratedRequests(config, alias, judgments, vectors);
        Map<Metric, RankEvalResult> metrics = new EnumMap<>(Metric.class);
        for (Metric metric : Metric.values()) {
            metrics.put(metric, client.evaluate(alias, index, requests, metric));
        }
        return new ConfigResult(config, metrics);
    }

    private List<RankEvalClient.RatedRequest> ratedRequests(
            EvalConfig config, String alias, List<Judgment> judgments, Map<String, float[]> vectors) {
        return judgments.stream()
                .map(judgment -> new RankEvalClient.RatedRequest(judgment,
                        bodies.body(config, alias, judgment.text(), vectors.get(judgment.id()))))
                .toList();
    }

    private static Map<String, List<String>> hitIdsOf(RankEvalResult esResult) {
        Map<String, List<String>> hitIds = new LinkedHashMap<>();
        esResult.queries().forEach((queryId, queryScore) -> hitIds.put(
                queryId,
                queryScore.hits().stream().map(RankEvalResult.RatedHit::movieId).toList()));
        return hitIds;
    }

    private int write(String alias, String index, List<Judgment> judgments, List<ConfigResult> results)
            throws IOException {
        List<String> unrated = RelevanceReport.unratedIds(judgments, results);
        List<String> pending = RelevanceReport.pendingLines(judgments, results,
                unrated.isEmpty() ? Map.of() : client.describe(alias, unrated));
        Files.createDirectories(OUTPUT);
        Files.writeString(OUTPUT.resolve("report.md"),
                RelevanceReport.markdown(index, judgments, results, pending.size()), StandardCharsets.UTF_8);
        Files.write(OUTPUT.resolve("pending.jsonl"), pending, StandardCharsets.UTF_8);
        return pending.size();
    }
}
