package com.bigfito.elastiflix.web.layout;

import com.bigfito.elastiflix.core.catalog.CatalogStatusService;
import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.web.locale.UiMessages;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Pone la cabecera, el pie y la etiqueta del modelo de embeddings en cada vista HTML.
 */
@ControllerAdvice(assignableTypes = HtmlPage.class)
@EnableConfigurationProperties(ElastiflixProperties.class)
public class LayoutAdvice {

    private final CatalogStatusService catalog;
    private final UiMessages messages;
    private final ElastiflixProperties properties;

    /**
     * Crea el consejo con la fachada del catálogo y las propiedades de la aplicación.
     *
     * @param catalog    alias, índice vigente y conteo
     * @param messages   textos de la cabecera y el pie
     * @param properties proveedor y etiqueta del modelo de embeddings
     */
    public LayoutAdvice(CatalogStatusService catalog, UiMessages messages, ElastiflixProperties properties) {
        this.catalog = catalog;
        this.messages = messages;
        this.properties = properties;
    }

    /**
     * Datos del cromo. Thymeleaf los ve como {@code shell}.
     *
     * <p>También quedan en la petición ({@link PageShells#REQUEST_ATTRIBUTE}), para que la página de error
     * los reutilice si el controlador falla después.</p>
     *
     * @param request petición en curso
     * @return pastilla, pie, modelo de embeddings y aviso de TMDB
     */
    @ModelAttribute("shell")
    public PageShell shell(HttpServletRequest request) {
        if (request != null && request.getAttribute(PageShells.REQUEST_ATTRIBUTE) instanceof PageShell ready) {
            return ready;
        }
        PageShell shell = PageShells.from(catalog.status(), request, messages, properties.embedding());
        if (request != null) {
            request.setAttribute(PageShells.REQUEST_ATTRIBUTE, shell);
        }
        return shell;
    }
}
