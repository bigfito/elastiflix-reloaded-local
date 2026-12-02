package com.bigfito.elastiflix.core.embedding;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.bigfito.elastiflix.core.error.EmbeddingException;
import com.bigfito.elastiflix.core.error.ErrorCode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Serializa la petición de {@code POST /embed} y valida la matriz de vectores devuelta por TEI.
 */
final class TeiVectors {

    private static final int MODEL_DIMENSIONS = VectorProjector.MODEL_DIMENSIONS;
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Logger LOG = LoggerFactory.getLogger(TeiVectors.class);

    private TeiVectors() {
    }

    static byte[] requestBody(List<String> inputs, URI embedUri) {
        try {
            return JSON.writeValueAsBytes(Map.of("inputs", inputs));
        } catch (JacksonException exception) {
            LOG.error("{} proveedor=tei url={} fase=serializacion", ErrorCode.TEI_UNAVAILABLE.code(), embedUri);
            throw new EmbeddingException(ErrorCode.TEI_UNAVAILABLE, exception);
        }
    }

    static List<float[]> parseResponse(byte[] body, int expectedCount, URI embedUri) {
        JsonNode root = readMatrix(body, embedUri);
        if (root.size() != expectedCount) {
            throw new EmbeddingException(ErrorCode.INCOMPLETE_EMBEDDING_BATCH);
        }
        List<float[]> vectors = new ArrayList<>(expectedCount);
        for (JsonNode row : root) {
            vectors.add(toVector(row));
        }
        return List.copyOf(vectors);
    }

    private static JsonNode readMatrix(byte[] body, URI embedUri) {
        JsonNode root = parseTree(body, embedUri);
        if (root == null || !root.isArray() || !allRowsAreArrays(root)) {
            LOG.error("{} proveedor=tei url={} respuesta=incompatible", ErrorCode.TEI_UNAVAILABLE.code(), embedUri);
            throw new EmbeddingException(ErrorCode.TEI_UNAVAILABLE);
        }
        return root;
    }

    private static JsonNode parseTree(byte[] body, URI embedUri) {
        try {
            return JSON.readTree(body);
        } catch (JacksonException exception) {
            LOG.error("{} proveedor=tei url={} respuesta=ilegible", ErrorCode.TEI_UNAVAILABLE.code(), embedUri);
            throw new EmbeddingException(ErrorCode.TEI_UNAVAILABLE, exception);
        }
    }

    private static boolean allRowsAreArrays(JsonNode root) {
        boolean valid = true;
        for (JsonNode row : root) {
            if (row == null || !row.isArray()) {
                valid = false;
                break;
            }
        }
        return valid;
    }

    private static float[] toVector(JsonNode row) {
        if (row.size() != MODEL_DIMENSIONS) {
            throw new EmbeddingException(ErrorCode.UNEXPECTED_VECTOR);
        }
        float[] vector = new float[MODEL_DIMENSIONS];
        for (int index = 0; index < MODEL_DIMENSIONS; index++) {
            vector[index] = finiteFloat(row.get(index));
        }
        return vector;
    }

    private static float finiteFloat(JsonNode cell) {
        if (cell == null || !cell.isNumber()) {
            throw new EmbeddingException(ErrorCode.UNEXPECTED_VECTOR);
        }
        float value = (float) cell.doubleValue();
        if (!Float.isFinite(value)) {
            throw new EmbeddingException(ErrorCode.UNEXPECTED_VECTOR);
        }
        return value;
    }
}
