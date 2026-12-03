package com.bigfito.elastiflix.eval;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La regla de mínimos usa decimal exacto, no {@code double}.
 */
class CopyFloorTest {

    @Test
    @DisplayName("0.521 menos 0.05 se redondea hacia abajo a 0.47")
    void shouldFloorTheExampleFromThePrimaryAndTheReplica() {
        // given
        BigDecimal replica = new BigDecimal("0.521");
        BigDecimal primary = new BigDecimal("0.546");

        // when
        BigDecimal lowest = CopyFloor.lowest(List.of(primary, replica));
        BigDecimal minimum = CopyFloor.floor(lowest);

        // then
        assertThat(lowest).isEqualByComparingTo("0.521");
        assertThat(minimum).isEqualByComparingTo("0.47");
    }

    @Test
    @DisplayName("un valor que ya cae en el centésimo no sube")
    void shouldNotRoundUpWhenTheRemainderIsExact() {
        // given
        BigDecimal lowest = new BigDecimal("0.500");

        // when
        BigDecimal minimum = CopyFloor.floor(lowest);

        // then
        assertThat(minimum).isEqualByComparingTo("0.45");
    }
}
