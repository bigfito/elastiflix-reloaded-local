package com.bigfito.elastiflix.web.layout;

/**
 * Lo que la cabecera, el selector de idioma, el pie y Acerca de necesitan en cada página.
 *
 * @param connectionLabel  texto de la pastilla de conexión
 * @param indexLabel       alias y conteo del pie
 * @param connected        si el catálogo respondió
 * @param catalogMissing   si Elasticsearch respondió pero el alias todavía no existe
 * @param tmdbNotice       atribución de TMDB en inglés
 * @param tmdbNoticeEs     misma atribución, en español
 * @param alias            nombre del alias configurado
 * @param moviePhrase      frase con el conteo, o aviso si no hay conteo
 * @param movies           conteo del catálogo con su unidad, por ejemplo {@code 6 899 películas}
 * @param modelLabel       nombre visible del modelo de embeddings configurado
 * @param eisEmbedding     {@code true} cuando el proveedor activo es {@code eis}
 * @param defaultJinaModel {@code true} cuando usa {@code eis} con la etiqueta predeterminada Jina
 * @param lang             código de idioma activo ({@code es} o {@code en})
 * @param esHref           enlace del botón {@code ES} conservando los parámetros actuales
 * @param enHref           enlace del botón {@code EN} conservando los parámetros actuales
 */
public record PageShell(
        String connectionLabel,
        String indexLabel,
        boolean connected,
        boolean catalogMissing,
        String tmdbNotice,
        String tmdbNoticeEs,
        String alias,
        String moviePhrase,
        String movies,
        String modelLabel,
        boolean eisEmbedding,
        boolean defaultJinaModel,
        String lang,
        String esHref,
        String enHref) {
}
