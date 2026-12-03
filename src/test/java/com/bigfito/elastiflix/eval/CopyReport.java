package com.bigfito.elastiflix.eval;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Informe por copia: Markdown para leerlo y JSON para recalibrar los mínimos.
 */
public final class CopyReport {

    private static final Metric[] METRICS = Metric.values();

    private CopyReport() {
    }

    /**
     * Tabla por copia y, al final, la mínima y el mínimo con la regla de 0.05.
     *
     * @param index  índice medido
     * @param scores una fila por configuración y copia
     * @return Markdown
     */
    public static String markdown(String index, List<CopyScore> scores) {
        StringBuilder text = new StringBuilder();
        text.append("# Copias de ").append(index).append('\n');
        text.append("| Configuración | Copia | Nodo | MRR@10 | P@10 | Recall@10 | nDCG@10 |\n");
        text.append("|---|---|---|---|---|---|---|\n");
        for (CopyScore score : scores) {
            text.append(row(score));
        }
        text.append("\n## Mínima y mínimo con margen\n");
        text.append("| Configuración | Métrica | Más baja | Mínimo |\n");
        text.append("|---|---|---|---|\n");
        for (EvalConfig config : configs(scores)) {
            text.append(floors(config, scores));
        }
        return text.toString();
    }

    /**
     * El mismo contenido en JSON, con decimales en texto para no perder el redondeo.
     *
     * @param index  índice medido
     * @param scores una fila por configuración y copia
     * @return JSON
     */
    public static String json(String index, List<CopyScore> scores) {
        ObjectNode root = new ObjectMapper().createObjectNode();
        root.put("index", index);
        root.set("scores", scoreNodes(scores));
        root.set("floors", floorNodes(scores));
        return root.toString();
    }

    private static String row(CopyScore score) {
        return "| `%s` | %s | %s | %s | %s | %s | %s |\n".formatted(
                score.result().config().key(),
                score.copy().role(),
                score.copy().node(),
                plain(score, Metric.MRR),
                plain(score, Metric.PRECISION),
                plain(score, Metric.RECALL),
                plain(score, Metric.NDCG));
    }

    private static String floors(EvalConfig config, List<CopyScore> scores) {
        StringBuilder text = new StringBuilder();
        for (Metric metric : List.of(Metric.MRR, Metric.NDCG)) {
            BigDecimal lowest = CopyFloor.lowest(values(config, metric, scores));
            text.append("| `%s` | %s | %s | %s |\n".formatted(
                    config.key(), metric.key(), lowest.toPlainString(), CopyFloor.floor(lowest).toPlainString()));
        }
        return text.toString();
    }

    private static ObjectNode scoreNodes(List<CopyScore> scores) {
        ObjectNode node = new ObjectMapper().createObjectNode();
        for (CopyScore score : scores) {
            ObjectNode metrics = node.putObject(key(score));
            for (Metric metric : METRICS) {
                metrics.put(metric.key(), plain(score, metric));
            }
        }
        return node;
    }

    private static ObjectNode floorNodes(List<CopyScore> scores) {
        ObjectNode node = new ObjectMapper().createObjectNode();
        for (EvalConfig config : configs(scores)) {
            ObjectNode metrics = node.putObject(config.key());
            for (Metric metric : List.of(Metric.MRR, Metric.NDCG)) {
                BigDecimal lowest = CopyFloor.lowest(values(config, metric, scores));
                ObjectNode entry = metrics.putObject(metric.key());
                entry.put("lowest", lowest.toPlainString());
                entry.put("minimum", CopyFloor.floor(lowest).toPlainString());
            }
        }
        return node;
    }

    private static List<BigDecimal> values(EvalConfig config, Metric metric, List<CopyScore> scores) {
        List<BigDecimal> values = new ArrayList<>();
        for (CopyScore score : scores) {
            if (score.result().config() == config) {
                values.add(score.score(metric));
            }
        }
        return values;
    }

    private static List<EvalConfig> configs(List<CopyScore> scores) {
        Map<EvalConfig, Boolean> seen = new LinkedHashMap<>();
        for (CopyScore score : scores) {
            seen.putIfAbsent(score.result().config(), Boolean.TRUE);
        }
        return List.copyOf(seen.keySet());
    }

    private static String key(CopyScore score) {
        return score.result().config().key() + ":" + score.copy().node();
    }

    private static String plain(CopyScore score, Metric metric) {
        return String.format(Locale.ROOT, "%s", score.score(metric).toPlainString());
    }
}
