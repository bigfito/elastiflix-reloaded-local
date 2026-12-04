package com.bigfito.elastiflix.core.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.bigfito.elastiflix.ElastiflixApplication;
import com.bigfito.elastiflix.core.error.ConfigurationException;
import com.bigfito.elastiflix.core.error.ErrorCode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.AnnotatedElementContext;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.io.TempDirFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Una CA ilegible detiene {@code SpringApplication} con {@code EFX-CFG-007} antes de crear el cliente.
 */
class ElasticsearchCaEnvironmentPostProcessorTest {

    private static final String URL = "--elastiflix.elasticsearch.url=https://127.0.0.1:9";

    private static final String API_KEY = "--elastiflix.elasticsearch.api-key=test-key";

    private static final String STORE_PIN = "changeit";

    @TempDir
    private Path tempDir;

    @Test
    @DisplayName("un archivo de CA que no existe aborta el arranque con EFX-CFG-007")
    void shouldReportInvalidCaWhenTheFileIsMissing() throws Exception {
        // when
        Throwable thrown = startWith(tempDir, argument(tempDir.resolve("ausente.crt")));

        // then
        assertAnalysis(thrown);
    }

    @Test
    @DisplayName("un directorio en la ruta de la CA aborta el arranque con EFX-CFG-007")
    void shouldReportInvalidCaWhenThePathIsADirectory() throws Exception {
        // when
        Throwable thrown = startWith(tempDir, argument(tempDir));

        // then
        assertAnalysis(thrown);
    }

    @Test
    @DisplayName("un archivo de CA vacío aborta el arranque con EFX-CFG-007")
    void shouldReportInvalidCaWhenTheFileIsEmpty() throws Exception {
        // given
        Path empty = tempDir.resolve("vacio.crt");
        Files.write(empty, new byte[0]);

        // when
        Throwable thrown = startWith(tempDir, argument(empty));

        // then
        assertAnalysis(thrown);
    }

    @Test
    @DisplayName("un PEM que no es un certificado aborta el arranque con EFX-CFG-007")
    void shouldReportInvalidCaWhenThePemIsNotACertificate() throws Exception {
        // given
        Path garbage = tempDir.resolve("basura.crt");
        Files.writeString(garbage, "esto no es un certificado\n");

        // when
        Throwable thrown = startWith(tempDir, argument(garbage));

        // then
        assertAnalysis(thrown);
    }

    @Test
    @DisplayName("ELASTICSEARCH_CA_CERT con ruta relativa se resuelve contra el directorio de trabajo y carga la CA")
    void shouldResolveRelativeCaCertificateAgainstWorkingDirectory(
            @TempDir(factory = WorkingDirectoryTempFactory.class) Path workTempDir) throws Exception {
        // given: PEM generado dentro del @TempDir sobre la misma raíz que el directorio de trabajo
        Path pem = Files.createDirectories(workTempDir.resolve(".cluster/certs/ca")).resolve("ca.crt");
        generateCertificate(workTempDir.resolve("ca.p12"), pem);
        Path relative = Path.of("").toAbsolutePath().relativize(pem.toAbsolutePath());
        assertThat(relative.isAbsolute()).isFalse();
        Files.writeString(workTempDir.resolve(".cluster/elasticsearch.env"), """
                ELASTICSEARCH_URL=https://127.0.0.1:9
                ELASTICSEARCH_API_KEY=test-key
                ELASTICSEARCH_CA_CERT='%s'
                """.formatted(relative), StandardCharsets.UTF_8);

        // when
        SpringApplication application = isolatedApplication(workTempDir);
        try (ConfigurableApplicationContext context = application.run()) {
            // then
            assertThat(context.getEnvironment().getProperty(ElasticsearchCaCertificate.PROPERTY))
                    .isEqualTo(relative.toString());
            assertThat(context.getEnvironment().getProperty(ElasticsearchCaCertificate.BUNDLE_PROPERTY))
                    .isEqualTo(ElasticsearchCaCertificate.BUNDLE_NAME);
            SslBundles bundles = context.getBean(SslBundles.class);
            KeyStore trustStore = bundles.getBundle(ElasticsearchCaCertificate.BUNDLE_NAME)
                    .getStores()
                    .getTrustStore();
            assertThat(trustStore.size()).isEqualTo(1);
        }
    }

    private static Throwable startWith(Path directory, String caArgument) {
        SpringApplication application = isolatedApplication(directory);
        return catchThrowable(() -> application.run(URL, API_KEY, caArgument));
    }

    private static SpringApplication isolatedApplication(Path directory) {
        SpringApplication application = new SpringApplication(ElastiflixApplication.class);
        application.setEnvironment(isolatedEnvironment());
        application.setResourceLoader(new LocalFileResourceLoader(directory));
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLogStartupInfo(false);
        return application;
    }

    private static ConfigurableEnvironment isolatedEnvironment() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().replace(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new SystemEnvironmentPropertySource(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, Map.of()));
        return environment;
    }

    private static String argument(Path path) {
        return "--elastiflix.elasticsearch.ca-certificate=" + path.toAbsolutePath();
    }

    private static void assertAnalysis(Throwable thrown) throws IOException {
        assertThat(thrown).isNotNull();
        assertThat(findConfiguration(thrown).errorCode()).isEqualTo(ErrorCode.INVALID_CA_CERTIFICATE);
        FailureAnalysis analysis = new ElasticsearchCredentialsFailureAnalyzer().analyze(thrown);
        assertThat(analysis.getDescription()).contains("EFX-CFG-007").contains("ELASTICSEARCH_CA_CERT");
        assertThat(analysis.getAction()).contains("ELASTICSEARCH_CA_CERT");
        String factories = new ClassPathResource("META-INF/spring.factories")
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(factories).contains(ElasticsearchCaEnvironmentPostProcessor.class.getName());
    }

    private static ConfigurationException findConfiguration(Throwable thrown) {
        Throwable current = thrown;
        while (current != null) {
            if (current instanceof ConfigurationException configuration) {
                return configuration;
            }
            current = current.getCause();
        }
        throw new AssertionError("no hubo ConfigurationException", thrown);
    }

    private static void generateCertificate(Path store, Path certificate) throws IOException, InterruptedException {
        runKeytool(List.of("-genkeypair", "-alias", "ca", "-keyalg", "RSA", "-keysize", "2048", "-validity", "365",
                "-storetype", "PKCS12", "-keystore", store.toString(), "-storepass", STORE_PIN,
                "-dname", "CN=elastiflix-test-ca", "-noprompt"));
        runKeytool(List.of("-exportcert", "-rfc", "-alias", "ca", "-keystore", store.toString(),
                "-storepass", STORE_PIN, "-file", certificate.toString()));
    }

    private static void runKeytool(List<String> arguments) throws IOException, InterruptedException {
        String executable = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")
                ? "keytool.exe" : "keytool";
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", executable).toString());
        command.addAll(arguments);
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (process.waitFor() != 0) {
            throw new IllegalStateException("keytool terminó con error: " + output);
        }
    }

    /**
     * Crea el directorio temporal bajo {@code target/} para que comparta unidad con el directorio de trabajo en
     * Windows y {@link Path#relativize(Path)} produzca una ruta relativa real.
     */
    static final class WorkingDirectoryTempFactory implements TempDirFactory {

        private static final Path BASE = Path.of("target", "junit-workdir");

        @Override
        public Path createTempDirectory(AnnotatedElementContext elementContext, ExtensionContext extensionContext)
                throws IOException {
            Files.createDirectories(BASE);
            return Files.createTempDirectory(BASE, "ca-");
        }
    }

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
}
