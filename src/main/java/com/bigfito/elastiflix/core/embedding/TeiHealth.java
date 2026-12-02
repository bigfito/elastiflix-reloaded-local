package com.bigfito.elastiflix.core.embedding;

/**
 * Resultado de comprobar {@code GET /health} en el servidor de Text Embeddings Inference.
 *
 * @param healthy    {@code true} cuando TEI respondió HTTP 200
 * @param url        URL base configurada de TEI
 * @param httpStatus código HTTP recibido, o {@code null} si falló la conexión o el tiempo de espera
 * @param errorCode  código {@code EFX-EMB-*} cuando {@code healthy} es {@code false}, o {@code null}
 */
public record TeiHealth(boolean healthy, String url, Integer httpStatus, String errorCode) {

    /**
     * Crea un estado saludable tras recibir HTTP 200.
     *
     * @param url        URL base de TEI
     * @param httpStatus código HTTP 200
     * @return estado saludable sin código de error
     */
    public static TeiHealth up(String url, int httpStatus) {
        return new TeiHealth(true, url, httpStatus, null);
    }

    /**
     * Crea un estado degradado cuando TEI no responde 200 o falla la llamada.
     *
     * @param url        URL base de TEI
     * @param httpStatus código HTTP recibido, o {@code null} si no hubo respuesta
     * @param errorCode  código del catálogo
     * @return estado caído con su código
     */
    public static TeiHealth down(String url, Integer httpStatus, String errorCode) {
        return new TeiHealth(false, url, httpStatus, errorCode);
    }
}
