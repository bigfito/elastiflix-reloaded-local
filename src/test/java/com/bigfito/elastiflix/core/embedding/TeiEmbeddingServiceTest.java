package com.bigfito.elastiflix.core.embedding;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.core.error.EmbeddingException;
import com.bigfito.elastiflix.core.error.ErrorCode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas unitarias de {@link TeiEmbeddingService} contra un {@link HttpServer} local efímero.
 */
class TeiEmbeddingServiceTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private HttpServer server;
    private ExecutorService executor;
    private TeiEmbeddingService service;

    @BeforeEach
    void startFakeServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        server.start();
    }

    @AfterEach
    void stopFakeServer() {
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
    @DisplayName("embedQuery envía POST /embed con Instruct y Query sin espacio y sin input_type ni dimensions")
    void shouldSendExactQwenQueryFormatWhenEmbeddingQuery() {
        // given
        List<CapturedCall> calls = new CopyOnWriteArrayList<>();
        server.createContext("/embed", exchange -> {
            byte[] body = exchange.getRequestBody().readAllBytes();
            calls.add(new CapturedCall(
                    exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(),
                    exchange.getRequestHeaders().getFirst("Content-Type"),
                    body));
            respondJson(exchange, 200, matrixJson(1, 0.5));
        });
        String instruction = "Given a movie description, retrieve matching plots";
        service = serviceWith(instruction, Duration.ofSeconds(2), Duration.ofSeconds(5));

        // when
        float[] vector = service.embedQuery("sueños dentro de sueños");

        // then
        assertThat(vector).hasSize(1024);
        assertThat(vector[0]).isEqualTo(0.5f);
        assertThat(calls).hasSize(1);
        CapturedCall call = calls.getFirst();
        assertThat(call.method()).isEqualTo("POST");
        assertThat(call.path()).isEqualTo("/embed");
        assertThat(call.contentType()).startsWith("application/json");
        JsonNode payload = JSON.readTree(call.body());
        assertThat(payload.propertyNames()).containsExactly("inputs");
        assertThat(payload.has("input_type")).isFalse();
        assertThat(payload.has("dimensions")).isFalse();
        assertThat(payload.get("inputs")).hasSize(1);
        assertThat(payload.get("inputs").get(0).asString())
                .isEqualTo("Instruct: Given a movie description, retrieve matching plots\n"
                        + "Query:sueños dentro de sueños");
    }

    @Test
    @DisplayName("embedDocuments divide 65 sinopsis en lotes 32+32+1, sin prefijo y conservando el orden")
    void shouldSplitDocumentsIntoBatchesOf32PreservingOrderWithoutPrefixes() {
        // given
        List<List<String>> receivedBatches = new CopyOnWriteArrayList<>();
        AtomicInteger nextMarker = new AtomicInteger(0);
        server.createContext("/embed", exchange -> {
            JsonNode payload = JSON.readTree(exchange.getRequestBody().readAllBytes());
            assertThat(payload.propertyNames()).containsExactly("inputs");
            List<String> batch = new ArrayList<>();
            List<String> rows = new ArrayList<>();
            for (JsonNode item : payload.get("inputs")) {
                batch.add(item.asString());
                rows.add(singleVectorJson(nextMarker.getAndIncrement()));
            }
            receivedBatches.add(batch);
            respondJson(exchange, 200, "[" + String.join(",", rows) + "]");
        });
        service = defaultService();
        List<String> inputs = new ArrayList<>();
        for (int index = 0; index < 65; index++) {
            inputs.add("Plot narrative number " + index);
        }

        // when
        List<float[]> vectors = service.embedDocuments(inputs);

        // then
        assertThat(receivedBatches).extracting(List::size).containsExactly(32, 32, 1);
        List<String> flattened = receivedBatches.stream().flatMap(List::stream).toList();
        assertThat(flattened).containsExactlyElementsOf(inputs);
        assertThat(flattened).allSatisfy(text -> assertThat(text)
                .doesNotContain("Instruct:")
                .doesNotContain("Query:"));
        assertThat(vectors).hasSize(65);
        for (int index = 0; index < 65; index++) {
            assertThat(vectors.get(index)).hasSize(1024);
            assertThat(vectors.get(index)[0]).isEqualTo((float) index);
        }
    }

    @Test
    @DisplayName("una lista de sinopsis vacía devuelve vacío sin hacer llamadas HTTP")
    void shouldReturnEmptyListWithoutCallingHttpWhenDocumentListIsEmpty() {
        // given
        AtomicInteger requests = new AtomicInteger();
        server.createContext("/embed", exchange -> {
            requests.incrementAndGet();
            respondJson(exchange, 200, "[]");
        });
        service = defaultService();

        // when
        List<float[]> vectors = service.embedDocuments(List.of());

        // then
        assertThat(vectors).isEmpty();
        assertThat(requests.get()).isZero();
    }

    @Test
    @DisplayName("un vector de 1023 dimensiones responde EFX-EMB-002")
    void shouldRejectVectorWithInvalidDimension() {
        // given
        server.createContext("/embed", exchange -> respondJson(exchange, 200, shortVectorMatrixJson(1023)));
        service = defaultService();

        // when / then
        assertEmbeddingCode(() -> service.embedQuery("titanic"), ErrorCode.UNEXPECTED_VECTOR);
    }

    @Test
    @DisplayName("un valor numérico que desborda a infinito en float responde EFX-EMB-002")
    void shouldRejectVectorWhenFloatConversionProducesNonFiniteValue() {
        // given
        String vector = "[[" + "0.0,".repeat(1023) + "1e40]]";
        server.createContext("/embed", exchange -> respondJson(exchange, 200, vector));
        service = defaultService();

        // when / then
        assertEmbeddingCode(() -> service.embedQuery("titanic"), ErrorCode.UNEXPECTED_VECTOR);
    }

    @Test
    @DisplayName("menos vectores que textos pedidos responde EFX-EMB-004")
    void shouldRejectIncompleteBatchWhenServerReturnsFewerVectors() {
        // given
        server.createContext("/embed", exchange -> respondJson(exchange, 200, matrixJson(1, 1.0)));
        service = defaultService();

        // when / then
        assertEmbeddingCode(
                () -> service.embedDocuments(List.of("primera sinopsis", "segunda sinopsis")),
                ErrorCode.INCOMPLETE_EMBEDDING_BATCH);
    }

    @Test
    @DisplayName("un texto nulo o en blanco responde EFX-EMB-003 sin hacer llamadas HTTP")
    void shouldRejectNullOrBlankTextWithoutHttpCalls() {
        // given
        AtomicInteger requests = new AtomicInteger();
        server.createContext("/embed", exchange -> {
            requests.incrementAndGet();
            respondJson(exchange, 200, matrixJson(1, 1.0));
        });
        service = defaultService();

        // when / then
        assertEmbeddingCode(() -> service.embedQuery(null), ErrorCode.EMPTY_EMBEDDING_TEXT);
        assertEmbeddingCode(() -> service.embedQuery("   "), ErrorCode.EMPTY_EMBEDDING_TEXT);
        assertEmbeddingCode(() -> service.embedDocuments(null), ErrorCode.EMPTY_EMBEDDING_TEXT);
        assertEmbeddingCode(
                () -> service.embedDocuments(Arrays.asList("sinopsis válida", "  ")),
                ErrorCode.EMPTY_EMBEDDING_TEXT);
        assertThat(requests.get()).isZero();
    }

    @Test
    @DisplayName("un tiempo de espera agotado responde EFX-EMB-005 y libera el servidor")
    void shouldFailWithTeiUnavailableWhenRequestTimesOut() {
        // given
        CountDownLatch releaseServer = new CountDownLatch(1);
        server.createContext("/embed", exchange -> {
            awaitQuietly(releaseServer);
            exchange.close();
        });
        service = serviceWith(
                ElastiflixProperties.Tei.DEFAULT_QUERY_INSTRUCTION, Duration.ofSeconds(1), Duration.ofMillis(80));

        // when / then
        try {
            assertEmbeddingCode(() -> service.embedQuery("consulta lenta"), ErrorCode.TEI_UNAVAILABLE);
        } finally {
            releaseServer.countDown();
        }
    }

    @Test
    @DisplayName("un error HTTP 500 responde EFX-EMB-005 y no registra el cuerpo de la respuesta en logs")
    void shouldFailWithTeiUnavailableOnHttpErrorWithoutLoggingResponseBody() {
        // given
        String sensitiveBody = "detalle-sensible-con-texto-del-usuario";
        server.createContext("/embed", exchange -> respondJson(exchange, 500, sensitiveBody));
        service = defaultService();
        Logger serviceLogger = (Logger) LoggerFactory.getLogger(TeiEmbeddingService.class);
        Logger vectorsLogger = (Logger) LoggerFactory.getLogger(TeiVectors.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        serviceLogger.addAppender(appender);
        vectorsLogger.addAppender(appender);

        // when / then
        try {
            assertEmbeddingCode(() -> service.embedQuery("consulta"), ErrorCode.TEI_UNAVAILABLE);
            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .anySatisfy(msg -> assertThat(msg).contains("EFX-EMB-005").contains("500"))
                    .allSatisfy(msg -> assertThat(msg).doesNotContain(sensitiveBody));
        } finally {
            serviceLogger.detachAppender(appender);
            vectorsLogger.detachAppender(appender);
        }
    }

    @Test
    @DisplayName("checkHealth usa GET /health sin POST y distingue 200, 503 y timeout")
    void shouldCheckHealthViaGetWithoutAccidentalPosts() {
        // given
        AtomicInteger embedCalls = new AtomicInteger();
        List<String> healthMethods = new CopyOnWriteArrayList<>();
        AtomicInteger statusToReturn = new AtomicInteger(200);
        CountDownLatch blockHealth = new CountDownLatch(1);
        AtomicInteger mode = new AtomicInteger(0);
        server.createContext("/embed", exchange -> {
            embedCalls.incrementAndGet();
            respondJson(exchange, 200, "[]");
        });
        server.createContext("/health", exchange -> {
            healthMethods.add(exchange.getRequestMethod());
            if (mode.get() == 1) {
                awaitQuietly(blockHealth);
                exchange.close();
                return;
            }
            respondJson(exchange, statusToReturn.get(), "");
        });
        service = serviceWith(
                ElastiflixProperties.Tei.DEFAULT_QUERY_INSTRUCTION,
                Duration.ofSeconds(1),
                Duration.ofMillis(80));

        // when / then
        try {
            TeiHealth up = service.checkHealth();
            assertThat(up.healthy()).isTrue();
            assertThat(up.httpStatus()).isEqualTo(200);
            assertThat(up.errorCode()).isNull();

            statusToReturn.set(503);
            TeiHealth unavailable = service.checkHealth();
            assertThat(unavailable.healthy()).isFalse();
            assertThat(unavailable.httpStatus()).isEqualTo(503);
            assertThat(unavailable.errorCode()).isEqualTo(ErrorCode.TEI_UNAVAILABLE.code());

            mode.set(1);
            TeiHealth timedOut = service.checkHealth();
            assertThat(timedOut.healthy()).isFalse();
            assertThat(timedOut.httpStatus()).isNull();
            assertThat(timedOut.errorCode()).isEqualTo(ErrorCode.TEI_UNAVAILABLE.code());

            assertThat(embedCalls.get()).isZero();
            assertThat(healthMethods).containsOnly("GET");
        } finally {
            blockHealth.countDown();
        }
    }

    private TeiEmbeddingService defaultService() {
        return serviceWith(
                ElastiflixProperties.Tei.DEFAULT_QUERY_INSTRUCTION,
                Duration.ofSeconds(2),
                Duration.ofSeconds(5));
    }

    private TeiEmbeddingService serviceWith(
            String instruction, Duration connectTimeout, Duration responseTimeout) {
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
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
                        new ElastiflixProperties.Tei(url, instruction, connectTimeout, responseTimeout)));
        return new TeiEmbeddingService(properties);
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static void respondJson(HttpExchange exchange, int status, String payload) throws IOException {
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
        exchange.close();
    }

    private static String matrixJson(int count, double firstValue) {
        List<String> rows = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            rows.add(singleVectorJson(firstValue));
        }
        return "[" + String.join(",", rows) + "]";
    }

    private static void assertEmbeddingCode(
            org.assertj.core.api.ThrowableAssert.ThrowingCallable action, ErrorCode expected) {
        assertThatThrownBy(action)
                .isInstanceOf(EmbeddingException.class)
                .extracting(thrown -> ((EmbeddingException) thrown).errorCode())
                .isEqualTo(expected);
    }

    private static String singleVectorJson(double firstValue) {
        return "[" + firstValue + ",0.0".repeat(1023) + "]";
    }

    private static String shortVectorMatrixJson(int dims) {
        return "[[0.5" + ",0.0".repeat(dims - 1) + "]]";
    }

    private record CapturedCall(String method, String path, String contentType, byte[] body) {
    }
}
