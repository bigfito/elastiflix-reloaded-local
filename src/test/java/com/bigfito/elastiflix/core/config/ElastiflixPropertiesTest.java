package com.bigfito.elastiflix.core.config;

import java.time.Duration;
import java.util.List;

import com.bigfito.elastiflix.core.error.ConfigurationException;
import com.bigfito.elastiflix.core.error.ErrorCode;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.metadata.BeanDescriptor;
import jakarta.validation.metadata.PropertyDescriptor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Los grupos que no vienen en el entorno usan los valores del plan.
 */
class ElastiflixPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesOnly.class)
            .withPropertyValues(
                    "elastiflix.elasticsearch.url=http://127.0.0.1:9",
                    "elastiflix.elasticsearch.api-key=test-key");

    @Test
    @DisplayName("sin el resto de propiedades quedan los valores por defecto, embeddings incluidos")
    void shouldUsePlanDefaultsWhenOptionalGroupsAreMissing() {
        runner.run(context -> {
            ElastiflixProperties properties = context.getBean(ElastiflixProperties.class);
            assertThat(properties.index().alias()).isEqualTo("elastiflix-reloaded");
            assertThat(properties.ingest().batchSize()).isEqualTo(100);
            assertThat(properties.poster().baseUrl()).isEqualTo("https://image.tmdb.org/t/p/w342");
            assertThat(properties.bootstrap().enabled()).isFalse();
            assertThat(properties.embedding().modelLabel()).isEqualTo("Qwen3-Embedding-0.6B");
            assertThat(properties.embedding().isDefaultModel()).isTrue();
            assertThat(properties.embedding().tei().url()).isEqualTo("http://127.0.0.1:8085");
            assertThat(properties.embedding().tei().queryInstruction())
                    .isEqualTo(ElastiflixProperties.Tei.DEFAULT_QUERY_INSTRUCTION);
            assertThat(properties.embedding().tei().connectTimeout()).isEqualTo(Duration.ofSeconds(5));
            assertThat(properties.embedding().tei().responseTimeout()).isEqualTo(Duration.ofSeconds(30));
            assertThat(properties.elasticsearch().caCertificate()).isEmpty();
            assertThat(properties.elasticsearch().hasCaCertificate()).isFalse();
            assertThat(properties.elasticsearch().toString()).contains("apiKey=****").doesNotContain("test-key");
            assertThat(properties.toString()).doesNotContain("test-key");
        });
    }

    @Test
    @DisplayName("la API key sigue enmascarada cuando la ruta de la CA viene con espacios")
    void shouldMaskTheApiKeyWhenTheCaCertificateIsPresent() {
        // given
        ElastiflixProperties.Elasticsearch configured = new ElastiflixProperties.Elasticsearch(
                "https://127.0.0.1:9200", "test-key", "  E:\\certs con espacios\\ca.crt  ");
        ElastiflixProperties.Elasticsearch blank = new ElastiflixProperties.Elasticsearch(
                "http://127.0.0.1:9", "test-key", "   ");

        // when
        String printed = configured.toString();

        // then
        assertThat(configured.caCertificate()).isEqualTo("E:\\certs con espacios\\ca.crt");
        assertThat(configured.hasCaCertificate()).isTrue();
        assertThat(blank.caCertificate()).isEmpty();
        assertThat(blank.hasCaCertificate()).isFalse();
        assertThat(printed).contains("apiKey=****").doesNotContain("test-key");
    }

    @Test
    @DisplayName("una etiqueta de modelo propia se recorta y deja de ser la predeterminada")
    void shouldKeepACustomModelLabel() {
        runner.withPropertyValues("elastiflix.embedding.model-label=  otro-modelo  ").run(context -> {
            ElastiflixProperties.Embedding embedding = context.getBean(ElastiflixProperties.class).embedding();
            assertThat(embedding.modelLabel()).isEqualTo("otro-modelo");
            assertThat(embedding.isDefaultModel()).isFalse();
        });
    }

    @Test
    @DisplayName("@Validated tiene qué validar: el alias es @NotBlank, en cascada desde el record")
    void shouldDeclareTheConstraintsThatValidatedChecks() {
        // given
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            // when
            BeanDescriptor root = validator.getConstraintsForClass(ElastiflixProperties.class);
            PropertyDescriptor alias = validator.getConstraintsForClass(ElastiflixProperties.Index.class)
                    .getConstraintsForProperty("alias");

            // then
            assertThat(root.getConstraintsForProperty("index").isCascaded()).isTrue();
            assertThat(annotationsOf(alias)).contains(NotBlank.class);
            assertThat(validator.validate(new ElastiflixProperties(null, null, null, null, null, null)))
                    .isEmpty();
        }
    }

    @Test
    @DisplayName("un alias en blanco no falla: el constructor ya lo rellenó")
    void shouldFillTheBlankAliasBeforeValidating() {
        runner.withPropertyValues("elastiflix.index.alias= ").run(context -> {
            assertThat(context).hasNotFailed();
            ElastiflixProperties properties = context.getBean(ElastiflixProperties.class);
            assertThat(properties.index().alias()).isEqualTo("elastiflix-reloaded");
        });
    }

    @Test
    @DisplayName("una URL no http o un timeout no positivo en TEI fallan con EFX-CFG-006")
    void shouldRejectInvalidTeiUrlOrTimeouts() {
        // when / then
        runner.withPropertyValues("elastiflix.embedding.tei.url=ftp://127.0.0.1:8085").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .rootCause()
                    .isInstanceOf(ConfigurationException.class)
                    .extracting(thrown -> ((ConfigurationException) thrown).errorCode())
                    .isEqualTo(ErrorCode.INVALID_TEI_CONFIG);
        });
        runner.withPropertyValues("elastiflix.embedding.tei.connect-timeout=0s").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .rootCause()
                    .isInstanceOf(ConfigurationException.class)
                    .extracting(thrown -> ((ConfigurationException) thrown).errorCode())
                    .isEqualTo(ErrorCode.INVALID_TEI_CONFIG);
        });
    }

    private static List<Class<?>> annotationsOf(PropertyDescriptor property) {
        assertThat(property).as("la propiedad no declara restricciones").isNotNull();
        return property.getConstraintDescriptors().stream()
                .<Class<?>>map(constraint -> constraint.getAnnotation().annotationType())
                .toList();
    }

    /**
     * Solo enlaza las propiedades. No arranca el cliente de Elasticsearch.
     */
    @Configuration
    @EnableConfigurationProperties(ElastiflixProperties.class)
    static class PropertiesOnly {
    }
}
