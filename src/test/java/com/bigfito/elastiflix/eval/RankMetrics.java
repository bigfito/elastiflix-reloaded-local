package com.bigfito.elastiflix.eval;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calcula en Java las cuatro métricas del harness con la misma definición que {@code _rank_eval} de
 * Elasticsearch 9.x ({@code k = 10}, {@code relevant_rating_threshold = 2}, {@code ignore_unlabeled = false}
 * y {@code dcg} con {@code normalize = true}).
 *
 * <p>Fuentes de cada fórmula (documentación oficial de Ranking Evaluation API en Elasticsearch 9.x,
 * {@code https://www.elastic.co/docs/reference/elasticsearch/rest-apis/search-rank-eval}, y clases del módulo
 * {@code modules/rank-eval} en {@code org.elasticsearch.index.rankeval}):</p>
 * <ul>
 *   <li><b>MRR@10</b> ({@code MeanReciprocalRank}): {@code 1 / rank} del primer documento entre los {@code k}
 *       primeros cuya calificación sea {@code >= 2}; {@code 0.0} si ninguno alcanza ese umbral.</li>
 *   <li><b>P@10</b> ({@code PrecisionAtK} con {@code ignore_unlabeled = false}): {@code relevantesRecuperados /
 *       recuperados}, donde {@code recuperados = min(resultados.size(), k)} porque los documentos sin juicio
 *       cuentan como falsos positivos; {@code 0.0} si la búsqueda no devuelve resultados.</li>
 *   <li><b>Recall@10</b> ({@code RecallAtK}): {@code relevantesRecuperadosEnTopK / totalRelevantesJuzgados},
 *       donde el denominador cuenta todos los documentos con calificación {@code >= 2} en los juicios de la
 *       consulta; {@code 0.0} si la consulta no tiene documentos relevantes juzgados.</li>
 *   <li><b>nDCG@10</b> ({@code DiscountedCumulativeGain} con {@code normalize = true} y
 *       {@code unknownDocRating = null}): {@code DCG@k / IDCG@k}, con ganancia {@code (2^rating - 1)} y
 *       descuento {@code log2(rank + 1)} para posiciones {@code rank = 1..min(resultados.size(), k)}. Los
 *       documentos sin juicio aportan ganancia {@code 0} pero conservan su posición. {@code IDCG@k} ordena de
 *       mayor a menor todas las calificaciones de la consulta y toma hasta {@code k = 10} (no hasta la cantidad
 *       de resultados devueltos); si {@code IDCG@k == 0}, el resultado es {@code 0.0}.</li>
 *   <li><b>Promedio</b> ({@code EvaluationMetric#combine}): media aritmética {@code suma / consultas.size()}
 *       sobre todas las consultas evaluadas.</li>
 * </ul>
 */
public final class RankMetrics {

    private static final double LOG2 = Math.log(2.0);

    private RankMetrics() {
    }

    /**
     * Evalúa las cuatro métricas de una configuración sobre todas las consultas.
     *
     * @param config    configuración evaluada
     * @param judgments consultas con sus juicios graduados
     * @param rankedIds ids devueltos por consulta, en orden de ranking
     * @return resultado con el mismo formato que {@code _rank_eval}
     */
    public static ConfigResult evaluateAll(
            EvalConfig config, List<Judgment> judgments, Map<String, List<String>> rankedIds) {
        Map<Metric, RankEvalResult> byMetric = new EnumMap<>(Metric.class);
        for (Metric metric : Metric.values()) {
            byMetric.put(metric, evaluate(metric, judgments, rankedIds));
        }
        return new ConfigResult(config, byMetric);
    }

    /**
     * Evalúa una métrica sobre todas las consultas y promedia sus puntuaciones.
     *
     * @param metric    métrica a calcular
     * @param judgments consultas en el orden del informe
     * @param rankedIds ids devueltos por id de consulta
     * @return promedio global y detalle por consulta con su top 10 calificado
     */
    public static RankEvalResult evaluate(
            Metric metric, List<Judgment> judgments, Map<String, List<String>> rankedIds) {
        Map<String, RankEvalResult.QueryScore> details = new LinkedHashMap<>();
        double sum = 0.0;
        for (Judgment judgment : judgments) {
            List<String> ids = rankedIds.getOrDefault(judgment.id(), List.of());
            RankEvalResult.QueryScore queryScore = evaluateQuery(metric, ids, judgment);
            details.put(judgment.id(), queryScore);
            sum += queryScore.score();
        }
        double mean = judgments.isEmpty() ? 0.0 : sum / judgments.size();
        return new RankEvalResult(mean, details);
    }

    /**
     * Evalúa una consulta individual y construye su lista de hasta {@code k = 10} resultados con juicio.
     *
     * @param metric   métrica a calcular
     * @param movieIds ids devueltos en orden de ranking
     * @param judgment consulta y mapa de calificaciones
     * @return puntuación de la consulta y primeros {@code k} resultados
     */
    public static RankEvalResult.QueryScore evaluateQuery(
            Metric metric, List<String> movieIds, Judgment judgment) {
        List<String> window = topK(movieIds);
        Map<String, Integer> ratings = judgment.ratings();
        List<RankEvalResult.RatedHit> hits = new ArrayList<>(window.size());
        for (String movieId : window) {
            hits.add(new RankEvalResult.RatedHit(movieId, ratings.get(movieId)));
        }
        return new RankEvalResult.QueryScore(score(metric, window, ratings), hits);
    }

    /**
     * Calcula el valor de una métrica para una consulta sobre una lista ordenada de ids.
     *
     * @param metric   métrica a calcular
     * @param movieIds ids ordenados (se consideran como máximo los {@link Metric#K} primeros)
     * @param ratings  calificaciones conocidas de la consulta
     * @return valor entre {@code 0.0} y {@code 1.0}
     */
    public static double score(Metric metric, List<String> movieIds, Map<String, Integer> ratings) {
        List<String> window = topK(movieIds);
        return switch (metric) {
            case MRR -> reciprocalRank(window, ratings);
            case PRECISION -> precisionAtK(window, ratings);
            case RECALL -> recallAtK(window, ratings);
            case NDCG -> ndcgAtK(window, ratings);
        };
    }

    private static List<String> topK(List<String> movieIds) {
        if (movieIds.size() <= Metric.K) {
            return movieIds;
        }
        return movieIds.subList(0, Metric.K);
    }

    private static double reciprocalRank(List<String> window, Map<String, Integer> ratings) {
        for (int index = 0; index < window.size(); index++) {
            if (isRelevant(ratings.get(window.get(index)))) {
                return 1.0d / (index + 1);
            }
        }
        return 0.0d;
    }

    private static double precisionAtK(List<String> window, Map<String, Integer> ratings) {
        if (window.isEmpty()) {
            return 0.0d;
        }
        int relevantRetrieved = 0;
        for (String movieId : window) {
            if (isRelevant(ratings.get(movieId))) {
                relevantRetrieved++;
            }
        }
        return (double) relevantRetrieved / window.size();
    }

    private static double recallAtK(List<String> window, Map<String, Integer> ratings) {
        int totalRelevant = 0;
        for (Integer rating : ratings.values()) {
            if (isRelevant(rating)) {
                totalRelevant++;
            }
        }
        if (totalRelevant == 0) {
            return 0.0d;
        }
        int relevantRetrieved = 0;
        for (String movieId : window) {
            if (isRelevant(ratings.get(movieId))) {
                relevantRetrieved++;
            }
        }
        return (double) relevantRetrieved / totalRelevant;
    }

    private static double ndcgAtK(List<String> window, Map<String, Integer> ratings) {
        List<Integer> idealRatings = ratings.values().stream()
                .sorted(Comparator.reverseOrder())
                .limit(Metric.K)
                .toList();
        double idcg = dcgOfRatings(idealRatings);
        if (idcg == 0.0d) {
            return 0.0d;
        }
        double dcg = 0.0d;
        for (int index = 0; index < window.size(); index++) {
            Integer rating = ratings.get(window.get(index));
            if (rating != null) {
                dcg += gain(rating) / discount(index + 1);
            }
        }
        return dcg / idcg;
    }

    private static double dcgOfRatings(List<Integer> ratings) {
        double dcg = 0.0d;
        for (int index = 0; index < ratings.size(); index++) {
            dcg += gain(ratings.get(index)) / discount(index + 1);
        }
        return dcg;
    }

    private static double gain(int rating) {
        return Math.pow(2.0d, rating) - 1.0d;
    }

    private static double discount(int rank) {
        return Math.log(rank + 1) / LOG2;
    }

    private static boolean isRelevant(Integer rating) {
        return rating != null && rating >= Metric.RELEVANT;
    }
}
