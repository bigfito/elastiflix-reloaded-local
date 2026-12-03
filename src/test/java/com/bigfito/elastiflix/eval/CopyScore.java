package com.bigfito.elastiflix.eval;

import java.math.BigDecimal;

/**
 * Las cuatro métricas de una configuración en una copia.
 *
 * @param copy   copia medida
 * @param result métricas calculadas con {@link RankMetrics}
 */
public record CopyScore(IndexCopy copy, ConfigResult result) {

    /**
     * La métrica como decimal exacto a partir de su representación más corta.
     *
     * @param metric métrica
     * @return el promedio de esa métrica en esta copia
     */
    public BigDecimal score(Metric metric) {
        return new BigDecimal(Double.toString(result.score(metric)));
    }
}
