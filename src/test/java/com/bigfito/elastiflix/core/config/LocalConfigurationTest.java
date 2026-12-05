package com.bigfito.elastiflix.core.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba la carga y precedencia de {@code .cluster/elasticsearch.env}, {@code .env}, {@code .env.local} y el
 * entorno del proceso sin leer la configuración real de la máquina.
 */
class LocalConfigurationTest {

    private static final String[] EXAMPLE_KEYS = {
            "ELASTIFLIX_INDEX_ALIAS", "ELASTIFLIX_EMBEDDING_MODEL_LABEL", "ELASTIFLIX_TEI_URL",
            "ELASTIFLIX_TEI_QUERY_INSTRUCTION", "ELASTIFLIX_TEI_CONNECT_TIMEOUT",
            "ELASTIFLIX_TEI_RESPONSE_TIMEOUT", "ELASTIFLIX_INGEST_BATCH_SIZE",
            "ELASTIFLIX_POSTER_BASE_URL", "SERVER_PORT",
            "COMPOSE_PROFILES", "STACK_VERSION", "CLUSTER_NAME", "LICENSE",
            "ELASTIC_PASSWORD", "KIBANA_PASSWORD",
            "KIBANA_SECURITY_ENCRYPTION_KEY", "KIBANA_SAVED_OBJECTS_ENCRYPTION_KEY",
            "KIBANA_REPORTING_ENCRYPTION_KEY",
            "ES_PORT", "KIBANA_PORT", "TEI_PORT", "APP_PORT",
            "ES_MEM_LIMIT", "KB_MEM_LIMIT"
    };

    private static final String CLUSTER_FILE = """
            ELASTICSEARCH_URL=https://cluster.invalid:9201
            ELASTICSEARCH_API_KEY=cluster-test
            ELASTIFLIX_INDEX_ALIAS=cluster-alias
            ELASTIFLIX_EMBEDDING_MODEL_LABEL=cluster-model
            SERVER_PORT=8070
            test.config.source=cluster
            """;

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
    @DisplayName("la plantilla .env.example comenta la conexión al clúster para no tapar .cluster/elasticsearch.env")
    void shouldProvideACompleteLocalExampleWithoutMaskingClusterEnv() throws IOException {
        // given
        Path templatePath = Path.of(".env.example");
        Resource template = new FileSystemResource(templatePath);
        String raw = Files.readString(templatePath, StandardCharsets.UTF_8);

        // when
        EnumerablePropertySource<?> example =
                (EnumerablePropertySource<?>) new DotenvPropertySourceLoader().load("example", template).getFirst();

        // then
        assertThat(raw)
                .contains("# ELASTICSEARCH_URL=https://<host>:<puerto>")
                .contains("# ELASTICSEARCH_API_KEY=")
                .contains("# ELASTICSEARCH_CA_CERT=");
        assertThat(example.getPropertyNames()).containsExactlyInAnyOrder(EXAMPLE_KEYS);
        assertThat(example.getProperty("ELASTIFLIX_INDEX_ALIAS")).isEqualTo("elastiflix-reloaded");
        assertThat(example.getProperty("ELASTIFLIX_EMBEDDING_MODEL_LABEL")).isEqualTo("Qwen3-Embedding-0.6B");
        assertThat(example.getProperty("ELASTIFLIX_TEI_URL")).isEqualTo("http://127.0.0.1:8085");
        assertThat(example.getProperty("ELASTIFLIX_TEI_QUERY_INSTRUCTION"))
                .isEqualTo("Given a web search query, retrieve relevant passages that answer the query");
        assertThat(example.getProperty("ELASTIFLIX_TEI_CONNECT_TIMEOUT")).isEqualTo("5s");
        assertThat(example.getProperty("ELASTIFLIX_TEI_RESPONSE_TIMEOUT")).isEqualTo("30s");
        assertThat(example.getProperty("SERVER_PORT")).isEqualTo("8080");
    }

    @Test
    @DisplayName("la plantilla deja el clúster propio con límites, puertos y claves de relleno")
    void shouldDocumentTheClusterSectionWithPlaceholders() throws IOException {
        // given
        Resource template = new FileSystemResource(Path.of(".env.example"));

        // when
        EnumerablePropertySource<?> example =
                (EnumerablePropertySource<?>) new DotenvPropertySourceLoader().load("example", template).getFirst();

        // then
        assertThat(example.getProperty("COMPOSE_PROFILES")).isEqualTo("gpu");
        assertThat(example.getProperty("STACK_VERSION")).isEqualTo("9.5.7");
        assertThat(example.getProperty("CLUSTER_NAME")).isEqualTo("elastiflix-reloaded");
        assertThat(example.getProperty("LICENSE")).isEqualTo("basic");
        assertThat(example.getProperty("ES_PORT")).isEqualTo("9201");
        assertThat(example.getProperty("KIBANA_PORT")).isEqualTo("5602");
        assertThat(example.getProperty("TEI_PORT")).isEqualTo("8085");
        assertThat(example.getProperty("APP_PORT")).isEqualTo("8080");
        assertThat(example.getProperty("ES_MEM_LIMIT")).isEqualTo("3221225472");
        assertThat(example.getProperty("KB_MEM_LIMIT")).isEqualTo("2147483648");
        assertThat(example.getProperty("ELASTIC_PASSWORD")).isEqualTo("cambia-esta-contrasena");
        assertThat(example.getProperty("KIBANA_PASSWORD")).isEqualTo("cambia-esta-contrasena");
        assertThat((String) example.getProperty("KIBANA_SECURITY_ENCRYPTION_KEY")).hasSizeGreaterThanOrEqualTo(32);
        assertThat((String) example.getProperty("KIBANA_SAVED_OBJECTS_ENCRYPTION_KEY")).hasSizeGreaterThanOrEqualTo(32);
        assertThat((String) example.getProperty("KIBANA_REPORTING_ENCRYPTION_KEY")).hasSizeGreaterThanOrEqualTo(32);
    }

    @Test
    @DisplayName("respeta la precedencia .cluster/elasticsearch.env < .env < .env.local < entorno del proceso")
    void shouldRespectPrecedenceAcrossClusterEnvLocalAndProcessEnvironment() throws IOException {
        // given: cada nivel deja un valor exclusivo en la propiedad inferior y sobrescribe las superiores
        write(".cluster/elasticsearch.env", CLUSTER_FILE);
        write(".env", """
                ELASTICSEARCH_URL=http://base.invalid
                ELASTIFLIX_EMBEDDING_MODEL_LABEL=base-model
                SERVER_PORT=8080
                """);
        write(".env.local", """
                ELASTIFLIX_EMBEDDING_MODEL_LABEL=local-model
                SERVER_PORT=8090
                """);
        Map<String, Object> processEnv = Map.of("ELASTIFLIX_EMBEDDING_MODEL_LABEL", "process-model");

        // when
        try (ConfigurableApplicationContext context = startWithEnv(tempDir, processEnv)) {
            Environment env = context.getEnvironment();

            // then
            assertThat(env.getProperty("elastiflix.index.alias")).isEqualTo("cluster-alias");
            assertThat(env.getProperty("elastiflix.elasticsearch.api-key")).isEqualTo("cluster-test");
            assertThat(env.getProperty("elastiflix.elasticsearch.url")).isEqualTo("http://base.invalid");
            assertThat(env.getProperty("server.port", Integer.class)).isEqualTo(8090);
            assertThat(env.getProperty("elastiflix.embedding.model-label")).isEqualTo("process-model");
        }
    }

    @Test
    @DisplayName("copiar .env.example como .env conserva la URL y la API key de .cluster/elasticsearch.env")
    void shouldPreserveClusterCredentialsWhenEnvExampleIsCopiedToEnv() throws IOException {
        // given
        write(".cluster/elasticsearch.env", CLUSTER_FILE);
        write(".env", Files.readString(Path.of(".env.example"), StandardCharsets.UTF_8));

        // when
        Map<String, String> resolved = propertiesIn(tempDir,
                "elastiflix.elasticsearch.url",
                "elastiflix.elasticsearch.api-key");

        // then
        assertThat(resolved)
                .containsEntry("elastiflix.elasticsearch.url", "https://cluster.invalid:9201")
                .containsEntry("elastiflix.elasticsearch.api-key", "cluster-test");
    }

    @Test
    @DisplayName("sin .cluster/elasticsearch.env ni archivos .env la aplicación arranca con la URL y la API key del entorno")
    void shouldStartWhenClusterAndEnvFilesAreMissing() {
        // given
        Map<String, Object> processEnv = Map.of(
                "ELASTICSEARCH_URL", "https://es01:9200",
                "ELASTICSEARCH_API_KEY", "ZmljdGljaWE=");

        // when
        try (ConfigurableApplicationContext context = startWithEnv(tempDir, processEnv)) {
            Environment env = context.getEnvironment();

            // then
            assertThat(env.getProperty("elastiflix.elasticsearch.url")).isEqualTo("https://es01:9200");
            assertThat(env.getProperty("elastiflix.elasticsearch.api-key")).isEqualTo("ZmljdGljaWE=");
            assertThat(env.getProperty("server.port", Integer.class)).isEqualTo(8080);
        }
    }

    private void write(String name, String content) throws IOException {
        Path target = tempDir.resolve(name);
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(target, content, StandardCharsets.UTF_8);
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
        return startWithEnv(directory, Map.of(), arguments);
    }

    private static ConfigurableApplicationContext startWithEnv(
            Path directory, Map<String, Object> processEnv, String... arguments) {
        SpringApplication application = new SpringApplication(EmptyConfiguration.class);
        application.setEnvironment(isolatedEnvironment(processEnv));
        application.setResourceLoader(new LocalFileResourceLoader(directory));
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLogStartupInfo(false);
        return application.run(arguments);
    }

    private static ConfigurableEnvironment isolatedEnvironment(Map<String, Object> processEnv) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().replace(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new SystemEnvironmentPropertySource(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, processEnv));
        return environment;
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

    /** Redirige únicamente los tres archivos importados; el resto del classpath sigue intacto. */
    private static final class LocalFileResourceLoader extends DefaultResourceLoader {

        private static final Set<String> IMPORTED = Set.of(
                "file:.cluster/elasticsearch.env", "file:.env", "file:.env.local");

        private final Path directory;

        private LocalFileResourceLoader(Path directory) {
            this.directory = directory;
        }

        @Override
        public Resource getResource(String location) {
            if (IMPORTED.contains(location)) {
                return new FileSystemResource(directory.resolve(location.substring("file:".length())));
            }
            return super.getResource(location);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class EmptyConfiguration {
    }
}
