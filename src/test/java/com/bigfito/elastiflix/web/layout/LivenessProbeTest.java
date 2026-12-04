package com.bigfito.elastiflix.web.layout;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import com.bigfito.elastiflix.core.catalog.CatalogStatus;
import com.bigfito.elastiflix.core.catalog.CatalogStatusService;
import com.bigfito.elastiflix.core.embedding.TeiEmbeddingService;
import com.bigfito.elastiflix.core.embedding.TeiHealth;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * El probe {@code /actuator/health/liveness} permanece {@code UP} aunque Elasticsearch y TEI estén caídos, sin
 * exponer más endpoints de Actuator que {@code health}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "elastiflix.elasticsearch.url=http://127.0.0.1:9",
        "elastiflix.elasticsearch.api-key=ZmljdGljaWE=",
        "elastiflix.elasticsearch.ca-certificate=",
        "elastiflix.embedding.tei.url=http://127.0.0.1:9"})
class LivenessProbeTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @MockitoBean
    private CatalogStatusService catalog;

    @MockitoBean
    private TeiEmbeddingService tei;

    @Test
    @DisplayName("/actuator/health/liveness responde 200 y UP cuando TEI y el catálogo están DOWN")
    void shouldReportLivenessUpWhenCatalogAndTeiAreDown() throws Exception {
        // given
        when(catalog.status()).thenReturn(new CatalogStatus(
                "elastiflix-reloaded", null, null, false, "EFX-ES-001"));
        when(tei.checkHealth()).thenReturn(TeiHealth.down("http://127.0.0.1:9", null, "EFX-EMB-005"));

        // when
        HttpResponse<String> global = get("/actuator/health");
        HttpResponse<String> liveness = get("/actuator/health/liveness");
        HttpResponse<String> root = get("/actuator");

        // then
        JsonNode globalBody = JSON.readTree(global.body());
        assertThat(global.statusCode()).isEqualTo(503);
        assertThat(globalBody.path("status").asString()).isEqualTo("DOWN");
        assertThat(globalBody.at("/components/elastiflixCatalog/status").asString()).isEqualTo("DOWN");
        assertThat(globalBody.at("/components/teiEmbedding/status").asString()).isEqualTo("DOWN");

        JsonNode livenessBody = JSON.readTree(liveness.body());
        assertThat(liveness.statusCode()).isEqualTo(200);
        assertThat(livenessBody.path("status").asString()).isEqualTo("UP");

        JsonNode links = JSON.readTree(root.body()).path("_links");
        assertThat(root.statusCode()).isEqualTo(200);
        assertThat(links.propertyNames()).containsOnly("self", "health", "health-path");
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Accept", "application/json")
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
