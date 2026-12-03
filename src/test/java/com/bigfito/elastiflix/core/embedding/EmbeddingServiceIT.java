package com.bigfito.elastiflix.core.embedding;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.bigfito.elastiflix.core.catalog.CatalogIndex;
import com.bigfito.elastiflix.core.client.MovieJsonMapper;
import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.core.model.Movie;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TEI devuelve vectores estables y reproduce los que la carga guardó en el catálogo.
 *
 * <p>Solo lee. No escribe índices ni registra vectores. Necesita TEI en marcha y un catálogo cargado con
 * el mismo modelo.</p>
 */
@SpringBootTest
class EmbeddingServiceIT {

    private static final String QUERY = "un barco de lujo choca con un iceberg en su viaje inaugural";
    private static final Path QUERY_FIXTURE = Path.of(
            "elasticsearch", "fixtures", "query-vector-titanic.json");
    private static final int DIMENSIONS = 1024;
    private static final List<String> IDS = List.of("597", "27205", "10681", "345887", "134");
    private static final double QUERY_COSINE = 0.999;
    private static final double DOCUMENT_COSINE = 0.999;
    private static final double PROJECTED_COSINE = 0.995;
    private static final int MEDIUM = 512;
    private static final int SMALL = 256;

    private final CatalogIndex catalog;
    private final ElastiflixProperties properties;
    private final EmbeddingService embeddings;

    /**
     * Spring no inyecta el constructor de una prueba si no lleva {@code @Autowired}.
     *
     * @param catalog    lectura del catálogo, con vectores
     * @param properties alias configurado
     * @param embeddings servicio de vectores
     */
    @Autowired
    EmbeddingServiceIT(CatalogIndex catalog, ElastiflixProperties properties, EmbeddingService embeddings) {
        this.catalog = catalog;
        this.properties = properties;
        this.embeddings = embeddings;
    }

    @Test
    @DisplayName("la consulta es estable y reproduce el vector Qwen3 del fixture")
    void shouldReturnAStableQueryVector() {
        float[] first = embeddings.embedQuery(QUERY);
        float[] second = embeddings.embedQuery(QUERY);

        assertThat(first).hasSize(DIMENSIONS);
        assertThat(CosineSimilarity.between(first, second)).isGreaterThanOrEqualTo(QUERY_COSINE);
        assertThat(CosineSimilarity.between(first, fixtureQueryVector())).isGreaterThanOrEqualTo(QUERY_COSINE);
    }

    @Test
    @DisplayName("las cinco sinopsis quedan cerca de plot_1024, plot_512 y plot_256")
    void shouldMatchStoredDocumentVectors() {
        Map<String, Movie> movies = moviesById();
        List<String> plots = new ArrayList<>();
        for (String id : IDS) {
            plots.add(movies.get(id).plot());
        }

        List<float[]> generated = embeddings.embedDocuments(plots);

        assertThat(generated).hasSize(IDS.size());
        for (int index = 0; index < IDS.size(); index++) {
            assertClose(movies.get(IDS.get(index)), generated.get(index));
        }
    }

    private static float[] fixtureQueryVector() {
        JsonMapper mapper = MovieJsonMapper.create();
        JsonNode values = mapper.readTree(QUERY_FIXTURE.toFile()).get("vector_1024");
        float[] vector = new float[values.size()];
        for (int index = 0; index < values.size(); index++) {
            vector[index] = values.get(index).floatValue();
        }
        return vector;
    }

    private static void assertClose(Movie movie, float[] generated) {
        assertThat(CosineSimilarity.between(generated, movie.plot1024()))
                .isGreaterThanOrEqualTo(DOCUMENT_COSINE);
        assertThat(CosineSimilarity.between(VectorProjector.project(generated, MEDIUM), movie.plot512()))
                .isGreaterThanOrEqualTo(PROJECTED_COSINE);
        assertThat(CosineSimilarity.between(VectorProjector.project(generated, SMALL), movie.plot256()))
                .isGreaterThanOrEqualTo(PROJECTED_COSINE);
    }

    private Map<String, Movie> moviesById() {
        List<Movie> found = catalog.readWithVectors(properties.index().alias(), IDS);
        Map<String, Movie> byId = new HashMap<>();
        for (Movie movie : found) {
            byId.put(movie.id(), movie);
        }
        // El catálogo vivo puede cambiar con una importación: sin estas películas la prueba no dice
        // nada del servicio, así que se omite en lugar de fallar.
        assumeTrue(byId.keySet().containsAll(IDS),
                () -> "El catálogo ya no tiene las películas " + IDS + "; solo encontró " + byId.keySet());
        return byId;
    }
}
