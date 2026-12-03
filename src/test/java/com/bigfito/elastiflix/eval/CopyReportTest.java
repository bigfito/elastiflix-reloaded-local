package com.bigfito.elastiflix.eval;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El informe nombra la copia y el mínimo que saldría de la regla.
 */
class CopyReportTest {

    @Test
    @DisplayName("el Markdown y el JSON muestran la medición más baja y su mínimo")
    void shouldShowTheLowestScoreAndTheFlooredMinimum() {
        // given
        List<CopyScore> scores = List.of(score("es02", true, List.of("a")), score("es03", false, List.of()));

        // when
        String markdown = CopyReport.markdown("indice", scores);
        String json = CopyReport.json("indice", scores);

        // then
        assertThat(markdown).contains("indice").contains("es02").contains("primaria").contains("es03");
        assertThat(markdown).contains("-0.05");
        assertThat(json).contains("\"index\":\"indice\"").contains("\"minimum\":\"-0.05\"");
    }

    private static CopyScore score(String node, boolean primary, List<String> ids) {
        Judgment judgment = new Judgment("q1", "es", "plot", "consulta", "a", Map.of("a", 3));
        ConfigResult result = RankMetrics.evaluateAll(
                EvalConfig.KNN_512, List.of(judgment), Map.of("q1", ids));
        return new CopyScore(new IndexCopy("indice", node, primary), result);
    }
}
