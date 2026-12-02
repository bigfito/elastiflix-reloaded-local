package com.bigfito.elastiflix.web.layout;

import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;

import com.bigfito.elastiflix.core.catalog.CatalogStatus;
import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.web.locale.LanguageSwitchLinks;
import com.bigfito.elastiflix.web.locale.SupportedLocale;
import com.bigfito.elastiflix.web.locale.UiMessages;

/**
 * Arma la cabecera y el pie a partir del estado del catálogo y de la configuración de embeddings.
 */
public final class PageShells {

    /**
     * Atributo de la petición donde {@link LayoutAdvice} deja el cromo ya armado.
     *
     * <p>Así la página de error de la misma petición no vuelve a leer el catálogo: con Elasticsearch caído,
     * serían dos rondas de timeouts.</p>
     */
    public static final String REQUEST_ATTRIBUTE = PageShell.class.getName();

    private PageShells() {
    }

    /**
     * Traduce el estado a un {@link PageShell} usando la configuración predeterminada de embeddings.
     *
     * @param status   alias, conteo y si hubo conexión
     * @param request  petición HTTP actual (puede ser {@code null})
     * @param messages catálogo de mensajes
     * @return el cromo de la página con enlaces {@code ES} y {@code EN}
     */
    public static PageShell from(CatalogStatus status, HttpServletRequest request, UiMessages messages) {
        return from(status, request, messages, ElastiflixProperties.Embedding.fallback());
    }

    /**
     * Traduce el estado, los parámetros de la petición y el proveedor de embeddings al cromo de la página.
     *
     * @param status    alias, conteo y si hubo conexión
     * @param request   petición HTTP actual (puede ser {@code null})
     * @param messages  catálogo de mensajes
     * @param embedding proveedor y etiqueta visible del modelo de embeddings
     * @return el cromo de la página con enlaces {@code ES} y {@code EN}
     */
    public static PageShell from(
            CatalogStatus status,
            HttpServletRequest request,
            UiMessages messages,
            ElastiflixProperties.Embedding embedding) {
        Locale locale = SupportedLocale.current();
        ElastiflixProperties.Embedding resolved = embedding == null
                ? ElastiflixProperties.Embedding.fallback() : embedding;
        boolean missing = CatalogTexts.missing(status.errorCode());
        String connection = CatalogTexts.connection(status.connected(), status.errorCode(), locale, messages);
        String index = missing
                ? messages.getFor(locale, "layout.catalog.index.missing", status.name())
                : CatalogTexts.indexLine(status.name(), status.documentCount(), locale, messages);
        String phrase = CatalogTexts.moviePhrase(status.documentCount(), locale, messages);
        boolean defaultJina = resolved.isEis()
                && ElastiflixProperties.Embedding.DEFAULT_MODEL_LABEL.equals(resolved.modelLabel());
        return new PageShell(
                connection,
                index,
                status.connected(),
                missing,
                CatalogTexts.TMDB,
                CatalogTexts.TMDB_ES,
                status.name(),
                phrase,
                CatalogTexts.movies(status.documentCount(), locale, messages),
                resolved.modelLabel(),
                resolved.isEis(),
                defaultJina,
                locale.getLanguage(),
                LanguageSwitchLinks.hrefFor(request, "es"),
                LanguageSwitchLinks.hrefFor(request, "en"));
    }
}
