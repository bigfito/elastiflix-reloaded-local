package com.bigfito.elastiflix.eval;

import java.util.ArrayList;
import java.util.List;

import com.bigfito.elastiflix.core.model.Movie;
import com.bigfito.elastiflix.search.query.KnnSettings;
import com.bigfito.elastiflix.search.query.SearchFilters;
import com.bigfito.elastiflix.search.query.SearchMode;
import com.bigfito.elastiflix.search.query.SearchQuery;
import com.bigfito.elastiflix.search.query.VectorField;
import com.bigfito.elastiflix.search.strategy.QueryVector;
import com.bigfito.elastiflix.search.strategy.VectorRequestBuilder;
import com.bigfito.elastiflix.search.transport.SearchTransport;

import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;

/**
 * Posición de las filas de {@code VectorSearchIT} en una copia del índice.
 */
public final class CopyRanks {

    /** Mismas filas que {@code VectorSearchIT}, en el mismo orden. */
    public static final List<Row> ROWS = List.of(
            new Row("un barco de lujo choca con un iceberg en su viaje inaugural", "597"),
            new Row("un joven náufrago comparte un bote salvavidas con un tigre de Bengala en medio del océano",
                    "87827"),
            new Row("un robot solitario que limpia la Tierra", "10681"));

    private static final int K = 100;
    private static final int CANDIDATES = 200;

    private final VectorRequestBuilder vectors;
    private final SearchTransport transport;

    /**
     * Crea el medidor con el armador k-NN de la aplicación.
     *
     * @param vectors   petición k-NN
     * @param transport quien llama a Elasticsearch
     */
    public CopyRanks(VectorRequestBuilder vectors, SearchTransport transport) {
        this.vectors = vectors;
        this.transport = transport;
    }

    /**
     * Posición 1-based dentro de los {@code k} resultados, o 0 si no aparece.
     *
     * @param ids     ids en el orden de la búsqueda
     * @param movieId película buscada
     * @return de 1 a {@code ids.size()}, o 0
     */
    public static int rankOf(List<String> ids, String movieId) {
        int index = ids.indexOf(movieId);
        if (index < 0) {
            return 0;
        }
        return index + 1;
    }

    /**
     * Mide las tres filas en los tres campos, en la copia indicada.
     *
     * @param index      índice concreto
     * @param preference {@code _only_nodes:<nodo>}
     * @param models     vector de 1024 de cada texto, en el orden de {@link #ROWS}
     * @return una línea por fila y campo
     */
    public List<String> measure(String index, String preference, List<float[]> models) {
        List<String> lines = new ArrayList<>();
        for (int row = 0; row < ROWS.size(); row++) {
            lines.add(line(index, preference, ROWS.get(row), models.get(row)));
        }
        return lines;
    }

    private String line(String index, String preference, Row row, float[] model) {
        return row.movieId() + " " + row.text()
                + " 256=" + place(index, preference, row, model, VectorField.PLOT_256)
                + " 512=" + place(index, preference, row, model, VectorField.PLOT_512)
                + " 1024=" + place(index, preference, row, model, VectorField.PLOT_1024);
    }

    private int place(String index, String preference, Row row, float[] model, VectorField field) {
        SearchQuery query = new SearchQuery(row.text(), SearchMode.VECTOR, null,
                new KnnSettings(field, K, CANDIDATES), SearchFilters.none(), 1, SearchQuery.PAGE_25);
        SearchResponse<Movie> response = transport.search(
                vectors.build(index, query, QueryVector.forField(model, field), preference, K), Movie.class);
        List<String> ids = new ArrayList<>();
        for (Hit<Movie> hit : response.hits().hits()) {
            ids.add(hit.id());
        }
        return rankOf(ids, row.movieId());
    }

    /**
     * Una fila de la tabla de verificación vectorial.
     *
     * @param text    consulta
     * @param movieId película buscada
     */
    public record Row(String text, String movieId) {
    }
}
