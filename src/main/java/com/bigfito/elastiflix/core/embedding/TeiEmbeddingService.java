package com.bigfito.elastiflix.core.embedding;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.core.error.EmbeddingException;
import com.bigfito.elastiflix.core.error.ErrorCode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Pide vectores de 1024 dimensiones a un servidor Text Embeddings Inference ({@code POST /embed}).
 *
 * <p>Se activa únicamente cuando {@code elastiflix.embedding.provider=tei}. Las consultas usan el formato
 * {@code Instruct: <instrucción>\nQuery:<texto>} sin espacio tras {@code Query:}; las sinopsis se envían
 * crudas en lotes de como máximo 32 textos.</p>
 */
@Component
@ConditionalOnProperty(
        prefix = "elastiflix.embedding",
        name = "provider",
        havingValue = "tei")
public class TeiEmbeddingService implements EmbeddingService, DisposableBean {

    /** Máximo de textos por llamada a {@code /embed} ({@code --max-client-batch-size} por defecto en TEI). */
    static final int BATCH_SIZE = 32;

    private static final int HTTP_OK = 200;
    private static final String JSON_MEDIA_TYPE = "application/json";
    private static final Logger LOG = LoggerFactory.getLogger(TeiEmbeddingService.class);

    private final HttpClient httpClient;
    private final String baseUrl;
    private final URI embedUri;
    private final URI healthUri;
    private final String queryInstruction;
    private final Duration responseTimeout;

    /**
     * Crea el servicio HTTP apuntando a la instancia TEI configurada.
     *
     * @param properties configuración de la aplicación con el bloque {@code elastiflix.embedding.tei}
     */
    public TeiEmbeddingService(ElastiflixProperties properties) {
        ElastiflixProperties.Tei tei = properties.embedding().tei();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(tei.connectTimeout())
                .build();
        this.baseUrl = tei.url();
        this.embedUri = URI.create(baseUrl + "/embed");
        this.healthUri = URI.create(baseUrl + "/health");
        this.queryInstruction = tei.queryInstruction();
        this.responseTimeout = tei.responseTimeout();
    }

    @Override
    public float[] embedQuery(String text) {
        requireText(text);
        String formatted = "Instruct: " + queryInstruction + "\nQuery:" + text;
        return embedBatch(List.of(formatted)).getFirst();
    }

    @Override
    public List<float[]> embedDocuments(List<String> texts) {
        requireValidTexts(texts);
        if (texts.isEmpty()) {
            return List.of();
        }
        List<float[]> vectors = new ArrayList<>(texts.size());
        for (int start = 0; start < texts.size(); start += BATCH_SIZE) {
            int end = Math.min(start + BATCH_SIZE, texts.size());
            vectors.addAll(embedBatch(texts.subList(start, end)));
        }
        return List.copyOf(vectors);
    }

    /**
     * Comprueba la disponibilidad de TEI mediante {@code GET /health}.
     *
     * @return resultado con {@code healthy=true} solo si responde HTTP 200
     */
    public TeiHealth checkHealth() {
        HttpRequest request = HttpRequest.newBuilder(healthUri)
                .timeout(responseTimeout)
                .GET()
                .build();
        return sendHealth(request);
    }

    @Override
    public void destroy() {
        httpClient.shutdownNow();
    }

    private List<float[]> embedBatch(List<String> inputs) {
        logBatch(inputs.size());
        byte[] payload = TeiVectors.requestBody(inputs, embedUri);
        HttpRequest request = HttpRequest.newBuilder(embedUri)
                .timeout(responseTimeout)
                .header("Content-Type", JSON_MEDIA_TYPE)
                .header("Accept", JSON_MEDIA_TYPE)
                .POST(HttpRequest.BodyPublishers.ofByteArray(payload))
                .build();
        HttpResponse<byte[]> response = sendEmbed(request);
        if (response.statusCode() != HTTP_OK) {
            LOG.error("{} proveedor=tei url={} status={}",
                    ErrorCode.TEI_UNAVAILABLE.code(), embedUri, response.statusCode());
            throw new EmbeddingException(ErrorCode.TEI_UNAVAILABLE);
        }
        return TeiVectors.parseResponse(response.body(), inputs.size(), embedUri);
    }

    private HttpResponse<byte[]> sendEmbed(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException exception) {
            LOG.error("{} proveedor=tei url={} tipo={}",
                    ErrorCode.TEI_UNAVAILABLE.code(), embedUri, exception.getClass().getSimpleName());
            throw new EmbeddingException(ErrorCode.TEI_UNAVAILABLE, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOG.error("{} proveedor=tei url={} tipo=InterruptedException",
                    ErrorCode.TEI_UNAVAILABLE.code(), embedUri);
            throw new EmbeddingException(ErrorCode.TEI_UNAVAILABLE, exception);
        }
    }

    private TeiHealth sendHealth(HttpRequest request) {
        TeiHealth result;
        try {
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            result = healthFromStatus(response.statusCode());
        } catch (IOException exception) {
            LOG.warn("{} salud TEI fallida url={} tipo={}",
                    ErrorCode.TEI_UNAVAILABLE.code(), healthUri, exception.getClass().getSimpleName());
            result = TeiHealth.down(baseUrl, null, ErrorCode.TEI_UNAVAILABLE.code());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOG.warn("{} salud TEI interrumpida url={}", ErrorCode.TEI_UNAVAILABLE.code(), healthUri);
            result = TeiHealth.down(baseUrl, null, ErrorCode.TEI_UNAVAILABLE.code());
        }
        return result;
    }

    private TeiHealth healthFromStatus(int status) {
        if (status == HTTP_OK) {
            return TeiHealth.up(baseUrl, status);
        }
        LOG.warn("{} salud TEI no disponible url={} status={}",
                ErrorCode.TEI_UNAVAILABLE.code(), healthUri, status);
        return TeiHealth.down(baseUrl, status, ErrorCode.TEI_UNAVAILABLE.code());
    }

    private static void requireValidTexts(List<String> texts) {
        if (texts == null) {
            throw new EmbeddingException(ErrorCode.EMPTY_EMBEDDING_TEXT);
        }
        for (String text : texts) {
            requireText(text);
        }
    }

    private static void requireText(String text) {
        if (text == null || text.isBlank()) {
            throw new EmbeddingException(ErrorCode.EMPTY_EMBEDDING_TEXT);
        }
    }

    private void logBatch(int size) {
        if (LOG.isDebugEnabled()) {
            LOG.debug("Lote de embeddings TEI: tamaño={} url={}", size, embedUri);
        }
    }
}
