package com.bigfito.elastiflix.core.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba la carga de {@code .env.local} sin leer la configuración real de la máquina.
 */
class LocalConfigurationTest {

    private static final String BASE_FILE = """
            ELASTICSEARCH_URL=http://base.invalid
            ELASTICSEARCH_API_KEY=base-test
            ELASTIFLIX_EMBEDDING_MODEL_LABEL=base-model
            SERVER_PORT=8080
            test.config.source=base
            """;

    private static final String LOCAL_FILE = """
            ELASTICSEARCH_URL=https://local.invalid
            ELASTICSEARCH_API_KEY=local-test
            ELASTIFLIX_EMBEDDING_MODEL_LABEL=local-model
            SERVER_PORT=8090
            test.config.source=local
            """;

    @TempDir
    private Path tempDir;

    @Test
    @DisplayName("sin .env.local se conserva la carga y los valores de .env")
    void shouldKeepEnvBehaviorWhenLocalFileIsMissing() throws IOException {
        // given
        write(".env", BASE_FILE);

        // when
        ResolvedConfig resolved = runIn(tempDir);

        // then
        assertThat(resolved).isEqualTo(new ResolvedConfig("base", "http://base.invalid", 8080, "base-model"));
    }

    @Test
    @DisplayName(".env.local se importa después de .env y sus valores tienen prioridad")
    void shouldOverrideEnvWithLocalFile() throws IOException {
        // given
        write(".env", BASE_FILE);
        write(".env.local", LOCAL_FILE);

        // when
        ResolvedConfig resolved = runIn(tempDir);

        // then
        assertThat(resolved).isEqualTo(new ResolvedConfig("local", "https://local.invalid", 8090, "local-model"));
    }

    @Test
    @DisplayName("los argumentos externos conservan prioridad sobre .env.local")
    void shouldKeepCommandLineArgumentsAboveLocalFile() throws IOException {
        // given
        write(".env", BASE_FILE);
        write(".env.local", LOCAL_FILE);

        // when
        ResolvedConfig resolved = runIn(tempDir, "--test.config.source=argument");

        // then
        assertThat(resolved.source()).isEqualTo("argument");
    }

    @Test
    @DisplayName(".env se lee como en Bash: las comillas que rodean un valor no llegan a la aplicación")
    void shouldReadQuotedValuesWithoutTheirQuotes() throws IOException {
        // given
        write(".env", """
                ELASTICSEARCH_URL=http://base.invalid
                ELASTICSEARCH_API_KEY=base-test
                ELASTIFLIX_TEI_QUERY_INSTRUCTION="Given a web search query, retrieve relevant passages"
                export ELASTIFLIX_EMBEDDING_MODEL_LABEL='Mi modelo'   # comentario
                test.config.source=base
                """);

        // when
        Map<String, String> resolved = propertiesIn(tempDir,
                "elastiflix.embedding.tei.query-instruction", "elastiflix.embedding.model-label");

        // then
        assertThat(resolved)
                .containsEntry("elastiflix.embedding.tei.query-instruction",
                        "Given a web search query, retrieve relevant passages")
                .containsEntry("elastiflix.embedding.model-label", "Mi modelo");
    }

    @Test
    @DisplayName("la plantilla .env.example contiene todos los valores públicos y deja las credenciales vacías")
    void shouldProvideACompleteLocalExampleWithoutCredentials() throws IOException {
        // given
        Resource template = new FileSystemResource(Path.of(".env.example"));

        // when
        EnumerablePropertySource<?> example =
                (EnumerablePropertySource<?>) new DotenvPropertySourceLoader().load("example", template).getFirst();

        // then
        assertThat(example.getProperty("ELASTICSEARCH_URL")).isEqualTo("https://localhost:9200");
        assertThat(example.getPropertyNames()).containsExactlyInAnyOrder(
                "ELASTICSEARCH_URL", "ELASTICSEARCH_API_KEY", "ELASTICSEARCH_CA_CERT",
                "ELASTIFLIX_INDEX_ALIAS", "ELASTIFLIX_EMBEDDING_MODEL_LABEL", "ELASTIFLIX_TEI_URL",
                "ELASTIFLIX_TEI_QUERY_INSTRUCTION", "ELASTIFLIX_TEI_CONNECT_TIMEOUT",
                "ELASTIFLIX_TEI_RESPONSE_TIMEOUT", "ELASTIFLIX_INGEST_BATCH_SIZE",
                "ELASTIFLIX_POSTER_BASE_URL", "SERVER_PORT");
        assertThat(example.getProperty("ELASTICSEARCH_API_KEY")).isEqualTo("");
        assertThat(example.getProperty("ELASTICSEARCH_CA_CERT")).isEqualTo("");
        assertThat(example.getProperty("ELASTIFLIX_EMBEDDING_MODEL_LABEL")).isEqualTo("Qwen3-Embedding-0.6B");
        assertThat(example.getProperty("ELASTIFLIX_TEI_URL")).isEqualTo("http://127.0.0.1:8085");
        assertThat(example.getProperty("ELASTIFLIX_TEI_QUERY_INSTRUCTION"))
                .isEqualTo("Given a web search query, retrieve relevant passages that answer the query");
        assertThat(example.getProperty("ELASTIFLIX_TEI_CONNECT_TIMEOUT")).isEqualTo("5s");
        assertThat(example.getProperty("ELASTIFLIX_TEI_RESPONSE_TIMEOUT")).isEqualTo("30s");
        assertThat(example.getProperty("SERVER_PORT")).isEqualTo("8080");
    }

    private void write(String name, String content) throws IOException {
        Files.writeString(tempDir.resolve(name), content, StandardCharsets.UTF_8);
    }

    private static Map<String, String> propertiesIn(Path directory, String... names) {
        try (ConfigurableApplicationContext context = start(directory)) {
            Map<String, String> values = new LinkedHashMap<>();
            for (String name : names) {
                values.put(name, context.getEnvironment().getProperty(name));
            }
            return values;
        }
    }

    private static ResolvedConfig runIn(Path directory, String... arguments) {
        try (ConfigurableApplicationContext context = start(directory, arguments)) {
            return resolved(context.getEnvironment());
        }
    }

    private static ConfigurableApplicationContext start(Path directory, String... arguments) {
        SpringApplication application = new SpringApplication(EmptyConfiguration.class);
        application.setResourceLoader(new LocalFileResourceLoader(directory));
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLogStartupInfo(false);
        return application.run(arguments);
    }

    private static ResolvedConfig resolved(Environment environment) {
        return new ResolvedConfig(
                environment.getProperty("test.config.source"),
                environment.getProperty("elastiflix.elasticsearch.url"),
                environment.getProperty("server.port", Integer.class),
                environment.getProperty("elastiflix.embedding.model-label"));
    }

    private record ResolvedConfig(String source, String url, int port, String modelLabel) {
    }

    /** Redirige únicamente los dos archivos importados; el resto del classpath sigue intacto. */
    private static final class LocalFileResourceLoader extends DefaultResourceLoader {

        private final Path directory;

        private LocalFileResourceLoader(Path directory) {
            this.directory = directory;
        }

        @Override
        public Resource getResource(String location) {
            if (location.equals("file:.env") || location.equals("file:.env.local")) {
                return new FileSystemResource(directory.resolve(location.substring("file:".length())));
            }
            return super.getResource(location);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class EmptyConfiguration {
    }
}
