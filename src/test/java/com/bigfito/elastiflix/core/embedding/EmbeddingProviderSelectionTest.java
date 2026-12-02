package com.bigfito.elastiflix.core.embedding;

import com.bigfito.elastiflix.core.catalog.CatalogIndex;
import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.core.error.ConfigurationException;
import com.bigfito.elastiflix.core.error.ErrorCode;

import co.elastic.clients.elasticsearch.ElasticsearchClient;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.opentest4j.TestAbortedException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Comprueba que solo exista un {@link EmbeddingService} activo según {@code elastiflix.embedding.provider}.
 */
class EmbeddingProviderSelectionTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(EmbeddingWiringConfig.class);

    @Test
    @DisplayName("sin definir provider se registra únicamente InferenceEmbeddingService")
    void shouldSelectEisWhenProviderPropertyIsMissing() {
        // when / then
        runner.run(context -> {
            assertThat(context).hasSingleBean(EmbeddingService.class);
            assertThat(context.getBean(EmbeddingService.class)).isInstanceOf(InferenceEmbeddingService.class);
            assertThat(context).doesNotHaveBean(TeiEmbeddingService.class);
            verifyNoInteractions(context.getBean(ElasticsearchClient.class));
        });
    }

    @Test
    @DisplayName("con provider=eis se registra únicamente InferenceEmbeddingService")
    void shouldSelectEisWhenProviderIsEis() {
        // when / then
        runner.withPropertyValues("elastiflix.embedding.provider=eis").run(context -> {
            assertThat(context).hasSingleBean(EmbeddingService.class);
            assertThat(context.getBean(EmbeddingService.class)).isInstanceOf(InferenceEmbeddingService.class);
            assertThat(context).doesNotHaveBean(TeiEmbeddingService.class);
        });
    }

    @Test
    @DisplayName("con provider=tei se registra únicamente TeiEmbeddingService y no existe InferenceEmbeddingService")
    void shouldSelectTeiWhenProviderIsTei() {
        // when / then
        runner.withPropertyValues("elastiflix.embedding.provider=tei").run(context -> {
            assertThat(context).hasSingleBean(EmbeddingService.class);
            assertThat(context.getBean(EmbeddingService.class)).isInstanceOf(TeiEmbeddingService.class);
            assertThat(context).doesNotHaveBean(InferenceEmbeddingService.class);
            verifyNoInteractions(context.getBean(ElasticsearchClient.class));
        });
    }

    @Test
    @DisplayName("con un proveedor desconocido el contexto falla de forma explícita con EFX-CFG-005")
    void shouldFailContextWhenProviderIsUnknown() {
        // when / then
        runner.withPropertyValues("elastiflix.embedding.provider=desconocido").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(ConfigurationException.class);
            Throwable root = context.getStartupFailure();
            while (root.getCause() != null) {
                root = root.getCause();
            }
            assertThat(((ConfigurationException) root).errorCode())
                    .isEqualTo(ErrorCode.INVALID_EMBEDDING_PROVIDER);
        });
    }

    @Test
    @DisplayName("las pruebas de integración ligadas a eis se omiten con Assumptions cuando el proveedor es tei")
    void shouldSkipEisBoundIntegrationTestsWhenProviderIsTei() {
        // given / when / then
        runner.withPropertyValues("elastiflix.embedding.provider=tei").run(context -> {
            ElastiflixProperties properties = context.getBean(ElastiflixProperties.class);
            CatalogIndex catalog = mock(CatalogIndex.class);
            DocumentEmbeddingCalibrationIT calibration = new DocumentEmbeddingCalibrationIT(
                    catalog, properties, context.getBeanProvider(InferenceEmbeddingService.class));
            EmbeddingServiceIT embeddingIt = new EmbeddingServiceIT(
                    catalog, properties, context.getBean(EmbeddingService.class));

            assertThatThrownBy(calibration::shouldMeasureDocumentCombinations)
                    .isInstanceOf(TestAbortedException.class)
                    .hasMessageContaining("eis");
            assertThatThrownBy(embeddingIt::shouldMatchTheQueryFixture)
                    .isInstanceOf(TestAbortedException.class)
                    .hasMessageContaining("eis");
            assertThatThrownBy(embeddingIt::shouldMatchStoredDocumentVectors)
                    .isInstanceOf(TestAbortedException.class)
                    .hasMessageContaining("eis");
            verifyNoInteractions(catalog);
        });
    }

    @Configuration
    @EnableConfigurationProperties(ElastiflixProperties.class)
    @Import({InferenceEmbeddingService.class, TeiEmbeddingService.class})
    static class EmbeddingWiringConfig {

        @Bean
        ElasticsearchClient elasticsearchClient() {
            return mock(ElasticsearchClient.class);
        }
    }
}
