package com.bigfito.elastiflix.eval;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/**
 * La regla del mínimo: la medición más baja, menos 0.05, redondeada hacia abajo a 2 decimales.
 *
 * <p>La resta y el redondeo van en {@link BigDecimal}, no en {@code double}.</p>
 */
public final class CopyFloor {

    private static final BigDecimal MARGIN = new BigDecimal("0.05");
    private static final int SCALE = 2;

    private CopyFloor() {
    }

    /**
     * La medición más baja de la colección.
     *
     * @param values mediciones de la misma métrica; no vacía
     * @return el menor valor
     */
    public static BigDecimal lowest(Collection<BigDecimal> values) {
        BigDecimal lowest = null;
        for (BigDecimal value : values) {
            lowest = smaller(lowest, value);
        }
        if (lowest == null) {
            throw new IllegalArgumentException("No hay mediciones");
        }
        return lowest;
    }

    /**
     * Aplica el margen y el redondeo hacia abajo.
     *
     * @param lowest la medición más baja, por ejemplo {@code 0.521}
     * @return por ejemplo {@code 0.47}
     */
    public static BigDecimal floor(BigDecimal lowest) {
        return lowest.subtract(MARGIN).setScale(SCALE, RoundingMode.FLOOR);
    }

    private static BigDecimal smaller(BigDecimal lowest, BigDecimal value) {
        if (lowest == null || value.compareTo(lowest) < 0) {
            return value;
        }
        return lowest;
    }
}
