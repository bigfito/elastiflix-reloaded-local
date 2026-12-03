package com.bigfito.elastiflix.eval;

/**
 * Una copia en marcha de un shard: la primaria o una réplica, en un nodo.
 *
 * @param index   índice concreto
 * @param node    nombre del nodo que la aloja
 * @param primary {@code true} si es la primaria
 */
public record IndexCopy(String index, String node, boolean primary) {

    /**
     * Fija la búsqueda a este nodo y a ningún otro.
     *
     * <p>Elasticsearch 9 documenta {@code _only_nodes} en {@code preference} de {@code _search} y en la cabecera
     * de cada búsqueda de {@code _msearch}: la petición solo se ejecuta en los nodos nombrados.</p>
     *
     * @return por ejemplo {@code _only_nodes:es02}
     */
    public String preference() {
        return "_only_nodes:" + node;
    }

    /**
     * Texto corto para el informe.
     *
     * @return {@code primaria} o {@code réplica}
     */
    public String role() {
        if (primary) {
            return "primaria";
        }
        return "réplica";
    }
}
