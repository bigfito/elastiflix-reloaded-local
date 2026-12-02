package com.bigfito.elastiflix.web.ingest;

import java.util.List;

import com.bigfito.elastiflix.core.catalog.CatalogStatus;
import com.bigfito.elastiflix.core.catalog.CatalogStatusService;
import com.bigfito.elastiflix.core.config.ElastiflixProperties;
import com.bigfito.elastiflix.ingest.job.JobView;
import com.bigfito.elastiflix.ingest.service.IngestService;
import com.bigfito.elastiflix.web.layout.LayoutAdvice;
import com.bigfito.elastiflix.web.locale.LocaleConfig;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Comprueba que «Cargar datos» y los textos de trabajo usen el proveedor y la etiqueta configurados en modo TEI.
 */
@WebMvcTest(controllers = {IngestController.class, IngestJobController.class}, properties = {
        "elastiflix.elasticsearch.url=http://localhost:9200",
        "elastiflix.elasticsearch.api-key=test",
        "elastiflix.embedding.provider=tei",
        "elastiflix.embedding.model-label=Qwen3-Embedding-0.6B"})
@EnableConfigurationProperties(ElastiflixProperties.class)
@Import({LayoutAdvice.class, LocaleConfig.class, MovieForms.class, UploadCheck.class, IngestLimits.class,
        IngestTranslator.class})
class IngestEmbeddingModelTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private IngestService ingest;

    @MockitoBean
    private CatalogStatusService catalog;

    @BeforeEach
    void setUp() {
        when(catalog.status()).thenReturn(new CatalogStatus("elastiflix-reloaded", "idx", 6899L, true, null));
    }

    @Test
    @DisplayName("la cabecera de Cargar datos muestra Qwen3-Embedding-0.6B en español y en inglés")
    void shouldShowConfiguredModelLabelOnIngestPage() throws Exception {
        // when / then
        mvc.perform(get("/cargar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("a partir de <code>plot</code> con Qwen3-Embedding-0.6B.")))
                .andExpect(content().string(not(containsString("jina-embeddings-v5-omni-small"))));

        mvc.perform(get("/cargar").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("from <code>plot</code> with Qwen3-Embedding-0.6B.")))
                .andExpect(content().string(not(containsString("jina-embeddings-v5-omni-small"))));
    }

    @Test
    @DisplayName("el plan de importación en bulk y append nombra Text Embeddings Inference y el modelo activo")
    void shouldDescribeTeiInImportPlanTexts() throws Exception {
        // given
        when(ingest.job("job-bulk")).thenReturn(validJob("bulk"));
        when(ingest.job("job-append")).thenReturn(validJob("append"));

        // when / then
        mvc.perform(get("/cargar/trabajos/job-bulk"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texts.importText").value(
                        containsString("con Text Embeddings Inference (Qwen3-Embedding-0.6B).")))
                .andExpect(jsonPath("$.texts.importText").value(
                        not(containsString("servicio de inferencia de Elasticsearch"))));

        mvc.perform(get("/cargar/trabajos/job-append").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texts.importText").value(
                        containsString("with Text Embeddings Inference (Qwen3-Embedding-0.6B).")))
                .andExpect(jsonPath("$.texts.importText").value(
                        not(containsString("Elasticsearch inference service"))));
    }

    private static JobView validJob(String mode) {
        return new JobView("id", "valido", "json", mode, 1024L, 4, 0, 0, 0,
                10, 10, 0, 0, 0, List.of(), List.of(), List.of(), List.of(), "", "", 100, 1, "");
    }
}
