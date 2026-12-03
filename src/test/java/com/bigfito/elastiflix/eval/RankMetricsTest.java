package com.bigfito.elastiflix.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Fija con valores calculados a mano las fórmulas de {@link RankMetrics} frente a {@code _rank_eval}.
 */
class RankMetricsTest {

    private static final double EPSILON = 1e-12;
    private static final double LOG2 = Math.log(2.0);

    @Test
    @DisplayName("relevante en primera posición alcanza 1.0 en MRR y en nDCG cuando el orden es ideal")
    void shouldScoreOneWhenIdealRelevantIsFirst() {
        // given
        Map<String, Integer> ratings = Map.of("597", 3, "44918", 2, "503", 1, "64", 0);
        List<String> hits = List.of("597", "44918", "503", "64", "u1", "u2", "u3", "u4", "u5", "u6");

        // when / then
        assertThat(RankMetrics.score(Metric.MRR, hits, ratings)).isCloseTo(1.0, within(EPSILON));
        assertThat(RankMetrics.score(Metric.PRECISION, hits, ratings)).isCloseTo(0.2, within(EPSILON));
        assertThat(RankMetrics.score(Metric.RECALL, hits, ratings)).isCloseTo(1.0, within(EPSILON));
        assertThat(RankMetrics.score(Metric.NDCG, hits, ratings)).isCloseTo(1.0, within(EPSILON));
    }

    @Test
    @DisplayName("calificación 1 no cuenta como relevante en MRR, P@10 ni Recall@10 pero sí aporta ganancia en nDCG")
    void shouldTreatRatingOneAsNonRelevantForBinaryMetricsButIncludeInNdcg() {
        // given
        Map<String, Integer> ratings = Map.of("10", 3, "20", 2, "30", 1, "40", 0);
        List<String> hits = List.of("30", "u1", "20", "10", "40", "u2", "u3", "u4", "u5", "u6");
        // DCG: pos1(r=1)->1/log2(2), pos2(unrated)->0, pos3(r=2)->3/log2(4), pos4(r=3)->7/log2(5)
        double expectedDcg = 1.0 / log2(2) + 3.0 / log2(4) + 7.0 / log2(5);
        // IDCG: [3, 2, 1, 0] -> 7/log2(2) + 3/log2(3) + 1/log2(4)
        double expectedIdcg = 7.0 / log2(2) + 3.0 / log2(3) + 1.0 / log2(4);

        // when / then
        assertThat(RankMetrics.score(Metric.MRR, hits, ratings)).isCloseTo(1.0 / 3.0, within(EPSILON));
        assertThat(RankMetrics.score(Metric.PRECISION, hits, ratings)).isCloseTo(2.0 / 10.0, within(EPSILON));
        assertThat(RankMetrics.score(Metric.RECALL, hits, ratings)).isCloseTo(2.0 / 2.0, within(EPSILON));
        assertThat(RankMetrics.score(Metric.NDCG, hits, ratings))
                .isCloseTo(expectedDcg / expectedIdcg, within(EPSILON));
    }

    @Test
    @DisplayName("sin películas relevantes recuperadas ni juzgadas devuelve cero sin dividir por cero")
    void shouldReturnZeroWhenNoRelevantDocumentsExistOrAreRetrieved() {
        // given
        Map<String, Integer> onlyGradeOne = Map.of("a", 1, "b", 0);
        Map<String, Integer> allZeros = Map.of("a", 0, "b", 0);
        Map<String, Integer> missedRelevant = Map.of("target", 3, "other", 2, "noise", 0);
        List<String> unratedAndNoise = List.of("u1", "noise", "u2");

        // when / then
        assertThat(RankMetrics.score(Metric.MRR, List.of("b", "a"), onlyGradeOne)).isZero();
        assertThat(RankMetrics.score(Metric.PRECISION, List.of("b", "a"), onlyGradeOne)).isZero();
        assertThat(RankMetrics.score(Metric.RECALL, List.of("b", "a"), onlyGradeOne)).isZero();
        // En onlyGradeOne: pos1="b"(0), pos2="a"(1) -> DCG = 1/log2(3), IDCG = 1/log2(2) = 1
        assertThat(RankMetrics.score(Metric.NDCG, List.of("b", "a"), onlyGradeOne))
                .isCloseTo(1.0 / log2(3), within(EPSILON));

        assertThat(RankMetrics.score(Metric.NDCG, List.of("a", "b"), allZeros)).isZero();
        assertThat(RankMetrics.score(Metric.MRR, unratedAndNoise, missedRelevant)).isZero();
        assertThat(RankMetrics.score(Metric.PRECISION, unratedAndNoise, missedRelevant)).isZero();
        assertThat(RankMetrics.score(Metric.RECALL, unratedAndNoise, missedRelevant)).isZero();
        assertThat(RankMetrics.score(Metric.NDCG, unratedAndNoise, missedRelevant)).isZero();
    }

    @Test
    @DisplayName("con menos de 10 resultados P@10 divide entre los recuperados e IDCG mantiene ventana 10")
    void shouldHandleFewerThanTenResultsAndEmptyResultsLikeRankEval() {
        // given
        Map<String, Integer> ratings = Map.of("597", 3, "27205", 1, "13", 2);
        List<String> threeHits = List.of("27205", "10681", "597");
        // pos1="27205"(1)->1/log2(2)=1, pos2="10681"(sin juicio)->0, pos3="597"(3)->7/log2(4)=3.5 => DCG = 4.5
        double expectedDcg = 1.0 / log2(2) + 7.0 / log2(4);
        // IDCG ordena [3, 2, 1]: 7/log2(2) + 3/log2(3) + 1/log2(4)
        double expectedIdcg = 7.0 / log2(2) + 3.0 / log2(3) + 1.0 / log2(4);

        // when / then
        assertThat(RankMetrics.score(Metric.MRR, threeHits, ratings)).isCloseTo(1.0 / 3.0, within(EPSILON));
        assertThat(RankMetrics.score(Metric.PRECISION, threeHits, ratings)).isCloseTo(1.0 / 3.0, within(EPSILON));
        assertThat(RankMetrics.score(Metric.RECALL, threeHits, ratings)).isCloseTo(1.0 / 2.0, within(EPSILON));
        assertThat(RankMetrics.score(Metric.NDCG, threeHits, ratings))
                .isCloseTo(expectedDcg / expectedIdcg, within(EPSILON));

        assertThat(RankMetrics.score(Metric.MRR, List.of(), ratings)).isZero();
        assertThat(RankMetrics.score(Metric.PRECISION, List.of(), ratings)).isZero();
        assertThat(RankMetrics.score(Metric.RECALL, List.of(), ratings)).isZero();
        assertThat(RankMetrics.score(Metric.NDCG, List.of(), ratings)).isZero();
    }

    @Test
    @DisplayName("empates de calificación en el DCG ideal y corte estricto a los 10 primeros resultados")
    void shouldHandleRatingTiesInIdealDcgAndTruncateBeyondTen() {
        // given
        Map<String, Integer> ratings = new LinkedHashMap<>();
        ratings.put("r3a", 3);
        ratings.put("r3b", 3);
        ratings.put("r2a", 2);
        ratings.put("r2b", 2);
        ratings.put("r2c", 2);
        for (int index = 1; index <= 8; index++) {
            ratings.put("r1_" + index, 1);
        }
        // 12 resultados: r2c queda en la posición 11 (fuera de k = 10)
        List<String> twelveHits = List.of(
                "u1", "r3b", "u2", "r2a", "u3", "u4", "u5", "u6", "u7", "r1_1", "r2c", "r3a");
        double expectedDcg = 7.0 / log2(3) + 3.0 / log2(5) + 1.0 / log2(11);
        // IDCG toma exactamente las 10 mejores calificaciones de las 13 juzgadas: [3, 3, 2, 2, 2, 1, 1, 1, 1, 1]
        List<Integer> topTenIdeal = List.of(3, 3, 2, 2, 2, 1, 1, 1, 1, 1);
        double expectedIdcg = 0.0;
        for (int index = 0; index < topTenIdeal.size(); index++) {
            expectedIdcg += (Math.pow(2.0, topTenIdeal.get(index)) - 1.0) / log2(index + 2);
        }

        // when
        Judgment judgment = new Judgment("q1", "es", "plot", "consulta", "r3a", ratings);
        RankEvalResult.QueryScore queryScore = RankMetrics.evaluateQuery(Metric.NDCG, twelveHits, judgment);

        // then
        assertThat(queryScore.hits()).hasSize(10);
        assertThat(queryScore.hits().get(0)).isEqualTo(new RankEvalResult.RatedHit("u1", null));
        assertThat(queryScore.hits().get(1)).isEqualTo(new RankEvalResult.RatedHit("r3b", 3));
        assertThat(queryScore.score()).isCloseTo(expectedDcg / expectedIdcg, within(EPSILON));
        assertThat(RankMetrics.score(Metric.MRR, twelveHits, ratings)).isCloseTo(0.5, within(EPSILON));
        assertThat(RankMetrics.score(Metric.PRECISION, twelveHits, ratings)).isCloseTo(2.0 / 10.0, within(EPSILON));
        // Total relevantes en juicios (>=2): r3a, r3b, r2a, r2b, r2c = 5; en top 10 solo entran r3b y r2a = 2
        assertThat(RankMetrics.score(Metric.RECALL, twelveHits, ratings)).isCloseTo(2.0 / 5.0, within(EPSILON));
    }

    @Test
    @DisplayName("evaluateAll promedia las consultas y conserva el detalle para el informe y pendientes")
    void shouldAverageQueriesAndPreserveRatedHitsInConfigResult() {
        // given
        Judgment first = new Judgment("q1", "es", "plot", "uno", "m1", Map.of("m1", 3, "m2", 0));
        Judgment second = new Judgment("q2", "en", "title", "dos", "m3", Map.of("m3", 3, "m4", 2));
        Map<String, List<String>> ranked = Map.of(
                "q1", List.of("m1", "unrated"),
                "q2", List.of("unrated", "m4"));

        // when
        ConfigResult result = RankMetrics.evaluateAll(EvalConfig.RRF_TITLE_256, List.of(first, second), ranked);

        // then
        // MRR: q1 = 1.0, q2 = 0.5 -> promedio = 0.75
        assertThat(result.score(Metric.MRR)).isCloseTo(0.75, within(EPSILON));
        // P@10: q1 = 1/2, q2 = 1/2 -> promedio = 0.5
        assertThat(result.score(Metric.PRECISION)).isCloseTo(0.5, within(EPSILON));
        // Recall@10: q1 = 1/1, q2 = 1/2 -> promedio = 0.75
        assertThat(result.score(Metric.RECALL)).isCloseTo(0.75, within(EPSILON));
        assertThat(result.targetRank(first)).isEqualTo(1);
        assertThat(result.targetRank(second)).isZero();
        assertThat(RelevanceReport.unratedIds(List.of(first, second), List.of(result)))
                .containsExactly("unrated");
    }

    private static double log2(int value) {
        return Math.log(value) / LOG2;
    }
}
