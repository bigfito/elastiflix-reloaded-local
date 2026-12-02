package com.bigfito.elastiflix.search.strategy;

import java.util.List;

import com.bigfito.elastiflix.core.model.Movie;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * La fórmula, el corte y el orden determinista de la fusión RRF en Java.
 */
class RrfFusionTest {

    @Test
    @DisplayName("suma una aportación por cada lista y conserva la película ya leída")
    void shouldSumOneContributionForEachListContainingTheMovie() {
        // given
        List<RankedHit> lexical = List.of(hit("a", 8.0), hit("b", 7.0));
        List<RankedHit> vector = List.of(hit("b", 0.9), hit("c", 0.8), hit("a", 0.7));

        // when
        List<RankedHit> fused = RrfFusion.fuse(lexical, vector, 10);

        // then
        assertThat(fused).extracting(hit -> hit.movie().id()).containsExactly("b", "a", "c");
        assertThat(fused.get(0).score()).isCloseTo(term(2) + term(1), within(1e-12));
        assertThat(fused.get(1).score()).isCloseTo(term(1) + term(3), within(1e-12));
        assertThat(fused.get(2).score()).isCloseTo(term(2), within(1e-12));
        assertThat(fused.getFirst().movie()).isSameAs(lexical.get(1).movie());
        assertThat(fused.get(2).movie()).isSameAs(vector.get(1).movie());
    }

    @Test
    @DisplayName("corta el resultado a k después de ordenar todas las películas")
    void shouldCutTheFusedResultToK() {
        // given
        List<RankedHit> lexical = List.of(hit("a", 4.0), hit("b", 3.0));
        List<RankedHit> vector = List.of(hit("c", 0.9), hit("d", 0.8));

        // when
        List<RankedHit> fused = RrfFusion.fuse(lexical, vector, 3);

        // then
        assertThat(fused).extracting(hit -> hit.movie().id()).containsExactly("a", "c", "b");
    }

    @Test
    @DisplayName("resuelve por id ascendente un empate de puntuación y mejor posición")
    void shouldBreakRemainingTiesByAscendingId() {
        // given
        List<RankedHit> lexical = List.of(hit("b", 4.0));
        List<RankedHit> vector = List.of(hit("a", 0.9));

        // when
        List<RankedHit> fused = RrfFusion.fuse(lexical, vector, 10);

        // then
        assertThat(fused).extracting(hit -> hit.movie().id()).containsExactly("a", "b");
        assertThat(fused).extracting(RankedHit::score).containsOnly(term(1));
    }

    private static RankedHit hit(String id, double score) {
        return RankedHit.scored(Movie.identified(id), score);
    }

    private static double term(int rank) {
        return 1d / (Rrf.RANK_CONSTANT + rank);
    }
}
