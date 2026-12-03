package com.bigfito.elastiflix.core.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.origin.Origin;
import org.springframework.boot.origin.OriginLookup;
import org.springframework.boot.origin.TextResourceOrigin;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ByteArrayResource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code .env} se lee como lo lee Bash con {@code set -a; . ./.env}.
 */
class DotenvPropertySourceLoaderTest {

    private final DotenvPropertySourceLoader loader = new DotenvPropertySourceLoader();

    @Test
    @DisplayName("las comillas dobles o simples que rodean un valor no forman parte de él")
    void shouldDropSurroundingQuotes() throws IOException {
        // given
        String content = """
                ELASTIFLIX_TEI_QUERY_INSTRUCTION="Given a web search query, retrieve relevant passages"
                ELASTIFLIX_EMBEDDING_MODEL_LABEL='Qwen3 local'
                """;

        // when
        EnumerablePropertySource<?> source = load(content);

        // then
        assertThat(source.getProperty("ELASTIFLIX_TEI_QUERY_INSTRUCTION"))
                .isEqualTo("Given a web search query, retrieve relevant passages");
        assertThat(source.getProperty("ELASTIFLIX_EMBEDDING_MODEL_LABEL")).isEqualTo("Qwen3 local");
    }

    @Test
    @DisplayName("una ruta de Windows con espacios conserva sus barras invertidas, con o sin comillas")
    void shouldKeepWindowsPathsIntact() throws IOException {
        // given
        String content = """
                QUOTED='E:\\02 - programming\\14 - elastic-cluster\\data\\certs\\ca\\ca.crt'
                DOUBLE="C:\\certs\\ca.crt"
                PLAIN=C:\\certs\\ca.crt
                """;

        // when
        EnumerablePropertySource<?> source = load(content);

        // then
        assertThat(source.getProperty("QUOTED"))
                .isEqualTo("E:\\02 - programming\\14 - elastic-cluster\\data\\certs\\ca\\ca.crt");
        assertThat(source.getProperty("DOUBLE")).isEqualTo("C:\\certs\\ca.crt");
        assertThat(source.getProperty("PLAIN")).isEqualTo("C:\\certs\\ca.crt");
    }

    @Test
    @DisplayName("comentarios, líneas vacías, export y valores vacíos siguen las reglas de Bash")
    void shouldFollowShellRulesForCommentsExportAndBlanks() throws IOException {
        // given
        String content = """
                # comentario

                export SERVER_PORT=8090
                ELASTICSEARCH_API_KEY=
                ELASTICSEARCH_URL=https://localhost:9200   # clúster local
                ELASTIFLIX_POSTER_BASE_URL=https://image.tmdb.org/t/p/w342#ancla
                QUOTED_HASH="valor # no es comentario"   # este sí
                SIN_IGUAL
                """;

        // when
        EnumerablePropertySource<?> source = load(content);

        // then
        assertThat(source.getPropertyNames()).containsExactly(
                "SERVER_PORT", "ELASTICSEARCH_API_KEY", "ELASTICSEARCH_URL", "ELASTIFLIX_POSTER_BASE_URL",
                "QUOTED_HASH");
        assertThat(source.getProperty("SERVER_PORT")).isEqualTo("8090");
        assertThat(source.getProperty("ELASTICSEARCH_API_KEY")).isEqualTo("");
        assertThat(source.getProperty("ELASTICSEARCH_URL")).isEqualTo("https://localhost:9200");
        assertThat(source.getProperty("ELASTIFLIX_POSTER_BASE_URL"))
                .isEqualTo("https://image.tmdb.org/t/p/w342#ancla");
        assertThat(source.getProperty("QUOTED_HASH")).isEqualTo("valor # no es comentario");
    }

    @Test
    @DisplayName("ignora el BOM de UTF-8 y conserva la línea de cada valor como origen")
    void shouldIgnoreByteOrderMarkAndTrackOrigin() throws IOException {
        // given
        String content = "\uFEFFELASTICSEARCH_URL=https://localhost:9200\nSERVER_PORT=8090\n";

        // when
        EnumerablePropertySource<?> source = load(content);

        // then
        assertThat(source.getProperty("ELASTICSEARCH_URL")).isEqualTo("https://localhost:9200");
        @SuppressWarnings("unchecked")
        Origin origin = ((OriginLookup<String>) source).getOrigin("SERVER_PORT");
        assertThat(origin).isInstanceOf(TextResourceOrigin.class);
        assertThat(((TextResourceOrigin) origin).getLocation().getLine()).isEqualTo(1);
    }

    @Test
    @DisplayName("un archivo sin variables no aporta fuentes de propiedades")
    void shouldReturnNoSourceForAnEmptyFile() throws IOException {
        // given
        ByteArrayResource resource = new ByteArrayResource("# solo comentarios\n".getBytes(StandardCharsets.UTF_8));

        // when
        List<PropertySource<?>> sources = loader.load(".env", resource);

        // then
        assertThat(sources).isEmpty();
        assertThat(loader.getFileExtensions()).containsExactly(DotenvPropertySourceLoader.EXTENSION);
    }

    private EnumerablePropertySource<?> load(String content) throws IOException {
        List<PropertySource<?>> sources = loader.load(
                ".env", new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8)));
        assertThat(sources).hasSize(1);
        return (EnumerablePropertySource<?>) sources.getFirst();
    }
}
