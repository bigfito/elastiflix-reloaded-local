package com.bigfito.elastiflix.web.about;

import com.bigfito.elastiflix.core.catalog.CatalogStatus;
import com.bigfito.elastiflix.core.catalog.CatalogStatusService;
import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.web.ingest.IngestLimits;
import com.bigfito.elastiflix.web.layout.LayoutAdvice;
import com.bigfito.elastiflix.web.locale.LocaleConfig;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica la etiqueta del modelo y los textos dependientes del proveedor en «Acerca de».
 */
class AboutEmbeddingModelTest {

    @Nested
    @WebMvcTest(controllers = AboutController.class, properties = {
            "elastiflix.elasticsearch.url=http://localhost:9200",
            "elastiflix.elasticsearch.api-key=test"})
    @Import({LayoutAdvice.class, LocaleConfig.class, IngestLimits.class})
    @EnableConfigurationProperties(ElastiflixProperties.class)
    class DefaultJinaModel {

        @Autowired
        private MockMvc mvc;

        @MockitoBean
        private CatalogStatusService catalog;

        @BeforeEach
        void connected() {
            when(catalog.status()).thenReturn(new CatalogStatus("elastiflix-reloaded", "idx", 6899L, true, null));
        }

        @Test
        @DisplayName("por defecto muestra jina-embeddings-v5-omni-small con su enlace y los textos de EIS")
        void shouldRenderDefaultJinaLabelAndEisTexts() throws Exception {
            // when / then
            mvc.perform(get("/acerca"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("<strong>jina-embeddings-v5-omni-small</strong>")))
                    .andExpect(content().string(containsString(
                            "href=\"https://huggingface.co/jinaai/jina-embeddings-v5-omni-small\">"
                                    + "jina-embeddings-v5-omni-small</a>")))
                    .andExpect(content().string(containsString("<code>input_type</code> <code>ingest</code>")))
                    .andExpect(content().string(containsString(
                            "generado con jina-embeddings-v5-omni-small")));
        }
    }

    @Nested
    @WebMvcTest(controllers = AboutController.class, properties = {
            "elastiflix.elasticsearch.url=http://localhost:9200",
            "elastiflix.elasticsearch.api-key=test",
            "elastiflix.embedding.provider=tei",
            "elastiflix.embedding.model-label=Qwen3-Embedding-0.6B"})
    @Import({LayoutAdvice.class, LocaleConfig.class, IngestLimits.class})
    @EnableConfigurationProperties(ElastiflixProperties.class)
    class TeiQwenModel {

        @Autowired
        private MockMvc mvc;

        @MockitoBean
        private CatalogStatusService catalog;

        @BeforeEach
        void connected() {
            when(catalog.status()).thenReturn(new CatalogStatus("elastiflix-reloaded", "idx", 6899L, true, null));
        }

        @Test
        @DisplayName("con TEI muestra Qwen3-Embedding-0.6B en español e inglés sin enlazar a Jina ni mencionar EIS")
        void shouldRenderQwenLabelWithoutJinaLinkOrEisTexts() throws Exception {
            // when / then
            mvc.perform(get("/acerca"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("<strong>Qwen3-Embedding-0.6B</strong>")))
                    .andExpect(content().string(containsString("<span>Qwen3-Embedding-0.6B</span>")))
                    .andExpect(content().string(containsString(
                            "Text Embeddings Inference (Qwen3-Embedding-0.6B, texto crudo sin prefijo)")))
                    .andExpect(content().string(containsString("<code>Instruct: …</code>")))
                    .andExpect(content().string(containsString("generado con Qwen3-Embedding-0.6B")))
                    .andExpect(content().string(not(containsString("jina-embeddings-v5-omni-small"))))
                    .andExpect(content().string(not(containsString("huggingface.co/jinaai"))))
                    .andExpect(content().string(not(containsString("input_type"))))
                    .andExpect(content().string(not(containsString("servicio de inferencia de Elasticsearch"))));

            mvc.perform(get("/acerca").param("lang", "en"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("<strong>Qwen3-Embedding-0.6B</strong>")))
                    .andExpect(content().string(containsString(
                            "Text Embeddings Inference (Qwen3-Embedding-0.6B, raw text with no prefix)")))
                    .andExpect(content().string(containsString("generated with Qwen3-Embedding-0.6B")))
                    .andExpect(content().string(not(containsString("jina-embeddings-v5-omni-small"))))
                    .andExpect(content().string(not(containsString("Elasticsearch inference service"))));
        }
    }

    @Nested
    @WebMvcTest(controllers = AboutController.class, properties = {
            "elastiflix.elasticsearch.url=http://localhost:9200",
            "elastiflix.elasticsearch.api-key=test",
            "elastiflix.embedding.provider=tei",
            "elastiflix.embedding.model-label=Qwen3<b>unsafe</b>"})
    @Import({LayoutAdvice.class, LocaleConfig.class, IngestLimits.class})
    @EnableConfigurationProperties(ElastiflixProperties.class)
    class EscapedModelLabel {

        @Autowired
        private MockMvc mvc;

        @MockitoBean
        private CatalogStatusService catalog;

        @BeforeEach
        void connected() {
            when(catalog.status()).thenReturn(new CatalogStatus("elastiflix-reloaded", "idx", 6899L, true, null));
        }

        @Test
        @DisplayName("la etiqueta del modelo se escapa en todas las interpolaciones HTML")
        void shouldEscapeHtmlCharactersInModelLabel() throws Exception {
            // when / then
            mvc.perform(get("/acerca"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Qwen3&lt;b&gt;unsafe&lt;/b&gt;")))
                    .andExpect(content().string(not(containsString("Qwen3<b>unsafe</b>"))));
        }
    }
}
