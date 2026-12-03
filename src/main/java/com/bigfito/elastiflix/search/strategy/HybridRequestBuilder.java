package com.bigfito.elastiflix.search.strategy;

import java.util.UUID;

import com.bigfito.elastiflix.search.query.SearchQuery;

import co.elastic.clients.elasticsearch.core.MsearchRequest;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.msearch.RequestItem;

import org.springframework.stereotype.Component;

/**
 * Arma el {@code _msearch} de la híbrida: el componente léxico y el k-NN.
 */
@Component
public class HybridRequestBuilder {

    private final LexicalQueryBuilder lexical;
    private final VectorRequestBuilder vectors;

    /**
     * Crea el armador de las dos búsquedas.
     *
     * @param lexical consulta de palabras y sus filtros
     * @param vectors petición k-NN del componente vectorial
     */
    public HybridRequestBuilder(LexicalQueryBuilder lexical, VectorRequestBuilder vectors) {
        this.lexical = lexical;
        this.vectors = vectors;
    }

    /**
     * Dos búsquedas con las películas sin vectores; RRF se calcula después en la aplicación.
     *
     * <p>Ambas comparten un {@code preference} nuevo ({@code elastiflix-<uuid>}), para que lean las mismas
     * copias del índice. La confirmación de un vacío usa {@code size} 1.</p>
     *
     * @param alias  nombre configurado del catálogo
     * @param query  consulta ya validada
     * @param vector vector de consulta, ya recortado
     * @param size   {@code size} de las dos búsquedas
     * @return la petición {@code _msearch}
     */
    public MsearchRequest build(String alias, SearchQuery query, float[] vector, int size) {
        return build(alias, query, vector, "elastiflix-" + UUID.randomUUID(), size);
    }

    /**
     * Las dos búsquedas fijadas a la misma copia del índice.
     *
     * <p>La aplicación sigue generando un {@code preference} nuevo. Quien mide por copia pasa
     * {@code _only_nodes:<nodo>} para que las dos partes lean esa copia y ninguna otra.</p>
     *
     * @param alias      nombre configurado del catálogo
     * @param query      consulta ya validada
     * @param vector     vector de consulta, ya recortado
     * @param preference valor compartido por las dos búsquedas; no se sustituye
     * @param size       {@code size} de las dos búsquedas
     * @return la petición {@code _msearch}
     */
    public MsearchRequest build(String alias, SearchQuery query, float[] vector, String preference, int size) {
        SearchRequest words = words(alias, query, preference, size);
        SearchRequest nearest = vectors.build(alias, query, vector, preference, size);
        return MsearchRequest.of(request -> request.searches(
                item(alias, preference, words),
                item(alias, preference, nearest)));
    }

    private SearchRequest words(String alias, SearchQuery query, String preference, int size) {
        return SearchRequest.of(request -> request
                .index(alias)
                .preference(preference)
                .size(size)
                .source(SearchSource.withoutVectors())
                .query(lexical.withFilters(query)));
    }

    private static RequestItem item(String alias, String preference, SearchRequest body) {
        return RequestItem.of(item -> item
                .header(header -> header.index(alias).preference(preference))
                .body(body));
    }
}
