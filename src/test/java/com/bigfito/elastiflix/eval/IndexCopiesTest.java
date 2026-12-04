package com.bigfito.elastiflix.eval;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * De {@code _cat/shards} solo entran las copias que ya están sirviendo.
 */
class IndexCopiesTest {

    @Test
    @DisplayName("la primaria y la réplica en marcha fijan _only_nodes a su nodo")
    void shouldKeepStartedCopiesInOrder() {
        // given
        List<IndexCopies.Row> rows = List.of(
                new IndexCopies.Row("elastiflix-reloaded-20261204-202843", "r", "STARTED", "es03"),
                new IndexCopies.Row("elastiflix-reloaded-20261204-202843", "p", "STARTED", "es02"),
                new IndexCopies.Row("elastiflix-reloaded-20261204-202843", "p", "RELOCATING", "es01"));

        // when
        List<IndexCopy> copies = IndexCopies.started(rows);

        // then
        assertThat(copies).containsExactly(
                new IndexCopy("elastiflix-reloaded-20261204-202843", "es03", false),
                new IndexCopy("elastiflix-reloaded-20261204-202843", "es02", true));
        assertThat(copies.get(1).preference()).isEqualTo("_only_nodes:es02");
        assertThat(copies.get(0).role()).isEqualTo("réplica");
    }
}
