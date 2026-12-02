package com.bigfito.elastiflix.core.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.bigfito.elastiflix.ElastiflixApplication;
import com.bigfito.elastiflix.core.error.ConfigurationException;
import com.bigfito.elastiflix.core.error.ErrorCode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Una CA ilegible detiene {@code SpringApplication} con {@code EFX-CFG-007} antes de crear el cliente.
 */
class ElasticsearchCaEnvironmentPostProcessorTest {

    private static final String URL = "--elastiflix.elasticsearch.url=https://127.0.0.1:9";

    private static final String API_KEY = "--elastiflix.elasticsearch.api-key=test-key";

    @TempDir
    private Path tempDir;

    @Test
    @DisplayName("un archivo de CA que no existe aborta el arranque con EFX-CFG-007")
    void shouldReportInvalidCaWhenTheFileIsMissing() throws Exception {
        // when
        Throwable thrown = startWith(argument(tempDir.resolve("ausente.crt")));

        // then
        assertAnalysis(thrown);
    }

    @Test
    @DisplayName("un directorio en la ruta de la CA aborta el arranque con EFX-CFG-007")
    void shouldReportInvalidCaWhenThePathIsADirectory() throws Exception {
        // when
        Throwable thrown = startWith(argument(tempDir));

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
        Throwable thrown = startWith(argument(empty));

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
        Throwable thrown = startWith(argument(garbage));

        // then
        assertAnalysis(thrown);
    }

    private static Throwable startWith(String caArgument) {
        SpringApplication application = new SpringApplication(ElastiflixApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        return catchThrowable(() -> application.run(URL, API_KEY, caArgument));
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
}
