package com.bigfito.elastiflix.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fija el contrato local del servicio TEI sin iniciar Docker ni descargar imágenes.
 */
class ComposeTeiTest {

    private static final Path COMPOSE = Path.of("compose.tei.yml");

    @Test
    @DisplayName("TEI solo publica en loopback y conserva los pesos en un volumen")
    void shouldExposeLoopbackPortAndPersistentModelVolume() throws IOException {
        // given
        Map<String, Object> root = loadCompose();

        // when
        Map<String, Object> gpu = map(at(root, "services", "tei"));
        Map<String, Object> cpu = map(at(root, "services", "tei-cpu"));

        // then
        for (Map<String, Object> service : List.of(gpu, cpu)) {
            assertThat(service.get("ports")).asList().containsExactly("127.0.0.1:8085:80");
            assertThat(service.get("volumes")).asList().containsExactly("tei-models:/data");
            assertThat(service.get("command")).asList().containsExactly(
                    "--model-id", "Qwen/Qwen3-Embedding-0.6B", "--max-client-batch-size", "32");
        }
        assertThat(map(root.get("volumes"))).containsKey("tei-models");
    }

    @Test
    @DisplayName("el servicio predeterminado usa TEI 1.10.1 y reserva una GPU NVIDIA")
    void shouldConfigureTheDefaultGpuService() throws IOException {
        // given
        Map<String, Object> root = loadCompose();

        // when
        Object devices = at(root, "services", "tei", "deploy", "resources", "reservations", "devices");

        // then
        assertThat(at(root, "services", "tei", "image"))
                .isEqualTo("ghcr.io/huggingface/text-embeddings-inference:89-1.10.1");
        assertThat(at(root, "services", "tei", "container_name")).isEqualTo("elastiflix-tei-qwen3");
        assertThat(devices).asList().containsExactly(Map.of(
                "driver", "nvidia", "count", 1, "capabilities", List.of("gpu")));
    }

    @Test
    @DisplayName("la variante cpu-1.10.1 es opcional y no declara reservas de GPU")
    void shouldProvideAnOptInCpuService() throws IOException {
        // given
        Map<String, Object> root = loadCompose();

        // when
        Map<String, Object> cpu = map(at(root, "services", "tei-cpu"));

        // then
        assertThat(cpu.get("image")).isEqualTo("ghcr.io/huggingface/text-embeddings-inference:cpu-1.10.1");
        assertThat(cpu.get("container_name")).isEqualTo("elastiflix-tei-qwen3-cpu");
        assertThat(cpu.get("profiles")).asList().containsExactly("cpu");
        assertThat(cpu).doesNotContainKey("deploy");
        assertThat(map(root.get("services"))).containsOnlyKeys("tei", "tei-cpu");
    }

    private static Map<String, Object> loadCompose() throws IOException {
        try (InputStream input = Files.newInputStream(COMPOSE)) {
            return map(new Yaml().load(input));
        }
    }

    private static Object at(Map<String, Object> root, String... path) {
        Object current = root;
        for (String key : path) {
            current = map(current).get(key);
        }
        return current;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        assertThat(value).isInstanceOf(Map.class);
        return (Map<String, Object>) value;
    }
}
