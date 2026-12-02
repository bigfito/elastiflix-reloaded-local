package com.bigfito.elastiflix.core.config;

import com.bigfito.elastiflix.core.error.ConfigurationException;
import com.bigfito.elastiflix.core.error.ErrorCode;

/**
 * Proveedores de embeddings admitidos por la aplicación.
 */
public enum EmbeddingProvider {

    /** Servicio de inferencia de Elasticsearch ({@code _inference}). */
    EIS("eis"),

    /** Text Embeddings Inference ({@code POST /embed}). */
    TEI("tei");

    private final String id;

    EmbeddingProvider(String id) {
        this.id = id;
    }

    /**
     * Valor de configuración del proveedor ({@code eis} o {@code tei}).
     *
     * @return identificador en minúsculas
     */
    public String id() {
        return id;
    }

    /**
     * Resuelve el proveedor configurado. {@code null} equivale al valor predeterminado ({@link #EIS}).
     *
     * @param raw valor recibido en {@code elastiflix.embedding.provider}
     * @return el proveedor resuelto
     */
    public static EmbeddingProvider from(String raw) {
        if (raw == null) {
            return EIS;
        }
        for (EmbeddingProvider candidate : values()) {
            if (candidate.id.equalsIgnoreCase(raw)) {
                return candidate;
            }
        }
        throw new ConfigurationException(ErrorCode.INVALID_EMBEDDING_PROVIDER);
    }
}
