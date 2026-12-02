package com.bigfito.elastiflix.web.layout;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.core.embedding.InferenceEmbeddingService;
import com.bigfito.elastiflix.core.embedding.TeiEmbeddingService;
import com.sun.net.httpserver.HttpServer;

import co.elastic.clients.elasticsearch.ElasticsearchClient;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * El indicador de salud de TEI solo existe en modo {@code tei} y consulta {@code GET /health}.
 */
class TeiHealthIndicatorTest {

    private HttpServer server;
    private ExecutorService executor;
    private TeiEmbeddingService service;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        server.start();
    }

    @AfterEach
    void stopServer() {
        if (service != null) {
            service.destroy();
        }
        if (server != null) {
            server.stop(0);
        }
        if (executor != null) {
            executor.close();
        }
    }

    @Test
    @DisplayName("GET /health con 200 publica UP con provider, url y status, sin detalles nulos")
    void shouldReportUpWhenTeiHealthReturns200() {
        // given
        server.createContext("/health", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        service = teiService(baseUrl, Duration.ofSeconds(2));
        TeiHealthIndicator indicator = new TeiHealthIndicator(service);

        // when
        Health health = indicator.health();

        // then
        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails())
                .containsEntry("provider", "tei")
                .containsEntry("url", baseUrl)
                .containsEntry("status", 200)
                .doesNotContainKey("errorCode");
        assertThat(health.getDetails().values()).doesNotContainNull();
    }

    @Test
    @DisplayName("una respuesta no 200 o un timeout en /health publican DOWN con EFX-EMB-005")
    void shouldReportDownWhenTeiHealthFailsOrTimesOut() {
        // given
        AtomicInteger mode = new AtomicInteger(0);
        CountDownLatch release = new CountDownLatch(1);
        server.createContext("/health", exchange -> {
            if (mode.get() == 1) {
                awaitQuietly(release);
                exchange.close();
                return;
            }
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        service = teiService(baseUrl, Duration.ofMillis(80));
        TeiHealthIndicator indicator = new TeiHealthIndicator(service);

        // when / then
        try {
            Health nonOk = indicator.health();
            assertThat(nonOk.getStatus()).isEqualTo(Status.DOWN);
            assertThat(nonOk.getDetails())
                    .containsEntry("provider", "tei")
                    .containsEntry("url", baseUrl)
                    .containsEntry("status", 503)
                    .containsEntry("errorCode", "EFX-EMB-005");

            mode.set(1);
            Health timedOut = indicator.health();
            assertThat(timedOut.getStatus()).isEqualTo(Status.DOWN);
            assertThat(timedOut.getDetails())
                    .containsEntry("provider", "tei")
                    .containsEntry("url", baseUrl)
                    .containsEntry("errorCode", "EFX-EMB-005")
                    .doesNotContainKey("status");
            assertThat(timedOut.getDetails().values()).doesNotContainNull();
        } finally {
            release.countDown();
        }
    }

    @Test
    @DisplayName("en modo eis no se registra TeiHealthIndicator ni se invoca Elasticsearch")
    void shouldRegisterIndicatorOnlyWhenProviderIsTei() {
        // given
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withUserConfiguration(HealthConfig.class);

        // when / then
        runner.run(context -> {
            assertThat(context).doesNotHaveBean(TeiHealthIndicator.class);
            verifyNoInteractions(context.getBean(ElasticsearchClient.class));
        });
        runner.withPropertyValues("elastiflix.embedding.provider=tei").run(context ->
                assertThat(context).hasSingleBean(TeiHealthIndicator.class));
    }

    private static TeiEmbeddingService teiService(String baseUrl, Duration responseTimeout) {
        ElastiflixProperties properties = new ElastiflixProperties(
                null,
                null,
                null,
                null,
                null,
                null,
                new ElastiflixProperties.Embedding(
                        "tei",
                        "Qwen3-Embedding-0.6B",
                        null,
                        null,
                        new ElastiflixProperties.Tei(baseUrl, null, Duration.ofSeconds(1), responseTimeout)));
        return new TeiEmbeddingService(properties);
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    @Configuration
    @EnableConfigurationProperties(ElastiflixProperties.class)
    @Import({InferenceEmbeddingService.class, TeiEmbeddingService.class, TeiHealthIndicator.class})
    static class HealthConfig {

        @Bean
        ElasticsearchClient elasticsearchClient() {
            return mock(ElasticsearchClient.class);
        }
    }
}
