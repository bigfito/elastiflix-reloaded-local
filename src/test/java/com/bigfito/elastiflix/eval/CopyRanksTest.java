package com.bigfito.elastiflix.eval;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La posición 0 significa que la película no está entre los k resultados.
 */
class CopyRanksTest {

    @Test
    @DisplayName("la primera posición es 1 y una ausencia es 0")
    void shouldCountFromOneAndUseZeroWhenMissing() {
        // given
        List<String> ids = List.of("597", "10681");

        // when / then
        assertThat(CopyRanks.rankOf(ids, "597")).isEqualTo(1);
        assertThat(CopyRanks.rankOf(ids, "10681")).isEqualTo(2);
        assertThat(CopyRanks.rankOf(ids, "87827")).isZero();
    }
}
