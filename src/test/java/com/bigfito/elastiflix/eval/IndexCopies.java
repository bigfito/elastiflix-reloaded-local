package com.bigfito.elastiflix.eval;

import java.util.ArrayList;
import java.util.List;

/**
 * Elige las copias que responden, a partir de las filas de {@code _cat/shards}.
 */
public final class IndexCopies {

    private IndexCopies() {
    }

    /**
     * Una fila de {@code _cat/shards}.
     *
     * @param index  índice
     * @param prirep {@code p} o {@code r}
     * @param state  estado del shard, por ejemplo {@code STARTED}
     * @param node   nodo que lo aloja
     */
    public record Row(String index, String prirep, String state, String node) {
    }

    /**
     * Se queda con los shards {@code STARTED}. El orden de entrada se conserva.
     *
     * @param rows filas del catálogo de shards
     * @return una copia por fila en marcha
     */
    public static List<IndexCopy> started(List<Row> rows) {
        List<IndexCopy> copies = new ArrayList<>();
        for (Row row : rows) {
            if ("STARTED".equals(row.state())) {
                copies.add(new IndexCopy(row.index(), row.node(), "p".equals(row.prirep())));
            }
        }
        return List.copyOf(copies);
    }
}
