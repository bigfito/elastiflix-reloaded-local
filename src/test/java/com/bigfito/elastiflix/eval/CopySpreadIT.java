package com.bigfito.elastiflix.eval;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.bigfito.elastiflix.core.catalog.CatalogIndex;
import com.bigfito.elastiflix.core.catalog.CatalogName;
import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.core.embedding.EmbeddingService;
import com.bigfito.elastiflix.search.query.SearchMode;
import com.bigfito.elastiflix.search.strategy.FullTextRequestBuilder;
import com.bigfito.elastiflix.search.strategy.HybridRequestBuilder;
import com.bigfito.elastiflix.search.strategy.VectorRequestBuilder;
import com.bigfito.elastiflix.search.transport.SearchTransport;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.cat.shards.ShardsRecord;
import co.elastic.clients.json.JsonpMapper;
import co.elastic.clients.transport.rest5_client.low_level.Rest5Client;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mide cada configuración en cada copia del índice. Se omite salvo {@code -Deval.copies=true}.
 *
 * <p>Solo lee. Escribe {@code target/eval/copies.md}, {@code copies.json} y {@code positions.md}. No corre en un
 * {@code -Pit} normal: sin la propiedad, la asunción la salta antes de hablar con el clúster.</p>
 */
@SpringBootTest
class CopySpreadIT {

    private static final long CATALOG_COUNT = 6_899L;
    private static final Path OUTPUT = Path.of("target", "eval");

    private final EmbeddingService embeddings;
    private final CopyQueries queries;
    private final CopyRanks ranks;
    private final RankEvalBodies bodies;
    private final RankEvalClient rankEval;
    private final ElasticsearchClient client;
    private final CatalogIndex catalog;
    private final ElastiflixProperties properties;

    /**
     * Spring no inyecta el constructor de una prueba si no lleva {@code @Autowired}.
     *
     * @param embeddings vectores de las consultas
     * @param fullText   armador léxico
     * @param vectors    armador k-NN
     * @param hybrid     armador del {@code _msearch}
     * @param transport  búsquedas
     * @param mapper     mapper del cliente, para comparar con {@code _rank_eval}
     * @param rest       cliente de bajo nivel de {@code _rank_eval}
     * @param client     {@code _cat/shards}, solo lectura
     * @param catalog    alias e índice concreto
     * @param properties alias configurado
     */
    @Autowired
    CopySpreadIT(EmbeddingService embeddings, FullTextRequestBuilder fullText, VectorRequestBuilder vectors,
            HybridRequestBuilder hybrid, SearchTransport transport, JsonpMapper mapper, Rest5Client rest,
            ElasticsearchClient client, CatalogIndex catalog, ElastiflixProperties properties) {
        this.embeddings = embeddings;
        this.queries = new CopyQueries(fullText, vectors, hybrid, transport);
        this.ranks = new CopyRanks(vectors, transport);
        this.bodies = new RankEvalBodies(fullText, vectors, mapper);
        this.rankEval = new RankEvalClient(rest);
        this.client = client;
        this.catalog = catalog;
        this.properties = properties;
    }

    @Test
    @DisplayName("cada copia del índice vigente queda medida en copies.md")
    void shouldMeasureEachCopyWhenRequested() throws IOException {
        // given
        Assumptions.assumeTrue("true".equals(System.getProperty("eval.copies")),
                () -> "Se omite: hace falta -Deval.copies=true");
        String alias = properties.index().alias();
        long counted = catalog.count(alias);
        Assumptions.assumeTrue(counted == CATALOG_COUNT, () ->
                "El catálogo cambió: se esperaban " + CATALOG_COUNT + " películas y hay " + counted);
        String index = concrete(alias);
        List<Judgment> judgments = JudgmentFile.read(JudgmentFile.DEFAULT);
        Map<String, float[]> models = embed(judgments);
        List<IndexCopy> copies = copies(index);

        // when
        List<CopyScore> scores = measure(index, copies, judgments, models);
        Files.createDirectories(OUTPUT);
        Files.writeString(OUTPUT.resolve("copies.md"), CopyReport.markdown(index, scores), StandardCharsets.UTF_8);
        Files.writeString(OUTPUT.resolve("copies.json"), CopyReport.json(index, scores), StandardCharsets.UTF_8);
        Files.writeString(OUTPUT.resolve("positions.md"), positions(index, copies), StandardCharsets.UTF_8);

        // then
        assertThatCopies(copies, scores);
        assertCloseToRankEval(alias, index, judgments, models, scores);
    }

    private List<CopyScore> measure(String index, List<IndexCopy> copies, List<Judgment> judgments,
            Map<String, float[]> models) {
        List<CopyScore> scores = new ArrayList<>();
        for (IndexCopy copy : copies) {
            for (EvalConfig config : EvalConfig.values()) {
                ConfigResult result = queries.evaluate(
                        config, index, copy.preference(), judgments, models);
                scores.add(new CopyScore(copy, result));
            }
        }
        return scores;
    }

    private List<IndexCopy> copies(String index) throws IOException {
        List<IndexCopies.Row> rows = new ArrayList<>();
        for (ShardsRecord record : client.cat().shards(request -> request.index(index)).shards()) {
            rows.add(new IndexCopies.Row(record.index(), record.prirep(), record.state(), record.node()));
        }
        return IndexCopies.started(rows);
    }

    private String positions(String index, List<IndexCopy> copies) {
        List<float[]> models = new ArrayList<>();
        for (CopyRanks.Row row : CopyRanks.ROWS) {
            models.add(embeddings.embedQuery(row.text()));
        }
        StringBuilder text = new StringBuilder();
        text.append("# Posiciones en ").append(index).append('\n');
        for (IndexCopy copy : copies) {
            text.append("## ").append(copy.role()).append(' ').append(copy.node()).append('\n');
            for (String line : ranks.measure(index, copy.preference(), models)) {
                text.append(line).append('\n');
            }
        }
        return text.toString();
    }

    private Map<String, float[]> embed(List<Judgment> judgments) {
        Map<String, float[]> models = new LinkedHashMap<>();
        for (Judgment judgment : judgments) {
            models.put(judgment.id(), embeddings.embedQuery(judgment.text()));
        }
        return models;
    }

    private String concrete(String alias) {
        if (catalog.describe(alias) instanceof CatalogName.Alias(String name, String index)) {
            return index;
        }
        throw new IllegalStateException(alias + " no es un alias");
    }

    private void assertCloseToRankEval(String alias, String index, List<Judgment> judgments,
            Map<String, float[]> models, List<CopyScore> scores) {
        for (EvalConfig config : EvalConfig.values()) {
            if (config.mode() == SearchMode.HYBRID) {
                continue;
            }
            List<RankEvalClient.RatedRequest> requests = judgments.stream()
                    .map(judgment -> new RankEvalClient.RatedRequest(judgment,
                            bodies.body(config, alias, judgment.text(), models.get(judgment.id()))))
                    .toList();
            for (Metric metric : Metric.values()) {
                double measured = rankEval.evaluate(alias, index, requests, metric).score();
                assertThat(scores)
                        .as("%s %s _rank_eval=%.4f", config.key(), metric.key(), measured)
                        .anyMatch(score -> score.result().config() == config
                                && Math.abs(score.result().score(metric) - measured) < 0.001d);
            }
        }
    }

    private static void assertThatCopies(List<IndexCopy> copies, List<CopyScore> scores) {
        assertThat(copies).isNotEmpty();
        assertThat(scores).hasSize(copies.size() * EvalConfig.values().length);
    }
}
