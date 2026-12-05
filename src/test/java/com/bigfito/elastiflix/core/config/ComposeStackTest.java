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
 * Fija el contrato de {@code compose.yml} sin iniciar Docker ni descargar imágenes.
 */
class ComposeStackTest {

    private static final Path COMPOSE = Path.of("compose.yml");
    private static final Path BOOTSTRAP = Path.of("compose.bootstrap.yml");
    private static final String SERVICES = "services";
    private static final String IMAGE = "image";
    private static final String PORTS = "ports";
    private static final String MEM_LIMIT = "mem_limit";
    private static final String ENVIRONMENT = "environment";
    private static final String ES_IMAGE =
            "docker.elastic.co/elasticsearch/elasticsearch:${STACK_VERSION:-9.5.7}";
    private static final String KIBANA_IMAGE = "docker.elastic.co/kibana/kibana:${STACK_VERSION:-9.5.7}";
    private static final String TEI_GPU = "ghcr.io/huggingface/text-embeddings-inference:89-1.10.1";
    private static final String TEI_CPU = "ghcr.io/huggingface/text-embeddings-inference:cpu-1.10.1";
    private static final String NODE_MEMORY = "${ES_MEM_LIMIT:-3221225472}";
    private static final String KIBANA_MEMORY = "${KB_MEM_LIMIT:-2147483648}";
    private static final String LIVENESS = "curl -fs http://localhost:8080/actuator/health/liveness";
    private static final String COMPLETED = "service_completed_successfully";
    private static final List<String> TEI_COMMAND = List.of(
            "--model-id", "Qwen/Qwen3-Embedding-0.6B", "--max-client-batch-size", "32");
    private static final List<String> TEI_CPU_COMMAND = List.of(
            "--model-id", "Qwen/Qwen3-Embedding-0.6B", "--max-client-batch-size", "32",
            "--max-batch-tokens", "2048");

    @Test
    @DisplayName("el proyecto se llama elastiflix-reloaded y declara el stack completo")
    void shouldNameTheProjectAndDeclareTheStack() throws IOException {
        // given
        Map<String, Object> root = load(COMPOSE);

        // when
        Map<String, Object> services = map(root.get(SERVICES));

        // then
        assertThat(root.get("name")).isEqualTo("elastiflix-reloaded");
        assertThat(services).containsOnlyKeys(
                "setup", "es01", "es02", "es03", "kibana", "es-apikey", "tei", "tei-cpu", "app");
        assertThat(Path.of("compose.tei.yml")).doesNotExist();
        for (Object service : services.values()) {
            assertThat(map(service)).doesNotContainKey("container_name");
        }
    }

    @Test
    @DisplayName("solo es01, Kibana, TEI y la app publican puertos, y solo en loopback")
    void shouldPublishLoopbackPortsOnTheEdgeServicesOnly() throws IOException {
        // given
        Map<String, Object> root = load(COMPOSE);

        // then
        assertThat(portsOf(root, "es01")).containsExactly("127.0.0.1:${ES_PORT:-9201}:9200");
        assertThat(portsOf(root, "kibana")).containsExactly("127.0.0.1:${KIBANA_PORT:-5602}:5601");
        assertThat(portsOf(root, "tei")).containsExactly("127.0.0.1:${TEI_PORT:-8085}:80");
        assertThat(portsOf(root, "tei-cpu")).containsExactly("127.0.0.1:${TEI_PORT:-8085}:80");
        assertThat(portsOf(root, "app")).containsExactly("127.0.0.1:${APP_PORT:-8080}:8080");
        assertThat(service(root, "es02")).doesNotContainKey(PORTS);
        assertThat(service(root, "es03")).doesNotContainKey(PORTS);
        assertThat(service(root, "setup")).doesNotContainKey(PORTS);
        assertThat(service(root, "es-apikey")).doesNotContainKey(PORTS);
    }

    @Test
    @DisplayName("los nodos, Kibana y la app tienen límite de memoria")
    void shouldLimitMemoryOfTheNodesKibanaAndTheApp() throws IOException {
        // given
        Map<String, Object> root = load(COMPOSE);

        // then
        for (String node : List.of("es01", "es02", "es03")) {
            assertThat(service(root, node).get(MEM_LIMIT)).isEqualTo(NODE_MEMORY);
        }
        assertThat(service(root, "kibana").get(MEM_LIMIT)).isEqualTo(KIBANA_MEMORY);
        assertThat(service(root, "app").get(MEM_LIMIT)).isEqualTo("1g");
    }

    @Test
    @DisplayName("Elasticsearch, Kibana y TEI usan tags fijos y solo la variante GPU reserva NVIDIA")
    void shouldPinImagesAndReserveGpuOnlyOnTheGpuVariant() throws IOException {
        // given
        Map<String, Object> root = load(COMPOSE);
        Map<String, Object> gpu = service(root, "tei");

        // when
        Object devices = at(root, SERVICES, "tei", "deploy", "resources", "reservations", "devices");

        // then
        for (String node : List.of("setup", "es01", "es02", "es03", "es-apikey")) {
            assertThat(service(root, node).get(IMAGE)).isEqualTo(ES_IMAGE);
        }
        assertThat(service(root, "kibana").get(IMAGE)).isEqualTo(KIBANA_IMAGE);
        assertThat(gpu.get(IMAGE)).isEqualTo(TEI_GPU);
        assertThat(gpu.get("profiles")).asList().containsExactly("gpu");
        assertThat(gpu.get("command")).asList().containsExactlyElementsOf(TEI_COMMAND);
        assertThat(devices).asList().containsExactly(Map.of(
                "driver", "nvidia", "count", 1, "capabilities", List.of("gpu")));
        assertThat(service(root, "tei-cpu")).doesNotContainKey("deploy");
        assertThat(service(root, "es01")).doesNotContainKey("deploy");
    }

    @Test
    @DisplayName("tei-cpu es el perfil cpu, publica el alias de red tei y limita los tokens por lote")
    void shouldExposeTheCpuVariantBehindTheTeiAlias() throws IOException {
        // given
        Map<String, Object> cpu = service(load(COMPOSE), "tei-cpu");

        // when
        Map<String, Object> network = map(map(cpu.get("networks")).get("default"));

        // then
        assertThat(cpu.get(IMAGE)).isEqualTo(TEI_CPU);
        assertThat(cpu.get("profiles")).asList().containsExactly("cpu");
        assertThat(cpu.get("command")).asList().containsExactlyElementsOf(TEI_CPU_COMMAND);
        assertThat(network.get("aliases")).asList().containsExactly("tei");
    }

    @Test
    @DisplayName("ningún servicio se reinicia solo")
    void shouldNotRestartAnyServiceAutomatically() throws IOException {
        // given
        Map<String, Object> services = map(load(COMPOSE).get(SERVICES));

        // then
        for (Map.Entry<String, Object> service : services.entrySet()) {
            assertThat(map(service.getValue()).getOrDefault("restart", "no"))
                    .as("restart de %s", service.getKey())
                    .isEqualTo("no");
        }
    }

    @Test
    @DisplayName("la app espera la API key y la variante de TEI que esté activa, y sondea liveness")
    void shouldStartTheAppAfterTheApiKeyAndTheActiveTei() throws IOException {
        // given
        Map<String, Object> app = service(load(COMPOSE), "app");
        Map<String, Object> depends = map(app.get("depends_on"));

        // then
        assertThat(app.get("build")).isEqualTo(".");
        assertThat(app.get(IMAGE)).isEqualTo("elastiflix-reloaded:local");
        assertThat(app.get("volumes")).asList().containsExactly("./.cluster:/app/.cluster:ro");
        assertThat(map(app.get(ENVIRONMENT)))
                .containsEntry("ELASTICSEARCH_URL", "https://es01:9200")
                .containsEntry("ELASTICSEARCH_CA_CERT", "/app/.cluster/certs/ca/ca.crt")
                .containsEntry("ELASTIFLIX_TEI_URL", "http://tei:80");
        assertThat(map(app.get("healthcheck")).get("test")).asList()
                .containsExactly("CMD-SHELL", LIVENESS);
        assertThat(map(depends.get("es-apikey")).get("condition")).isEqualTo(COMPLETED);
        assertThat(map(depends.get("tei")))
                .containsEntry("condition", "service_healthy")
                .containsEntry("required", Boolean.FALSE);
        assertThat(map(depends.get("tei-cpu")))
                .containsEntry("condition", "service_healthy")
                .containsEntry("required", Boolean.FALSE);
    }

    @Test
    @DisplayName("los datos del clúster y Kibana van a elasticsearch/data y TEI conserva su volumen")
    void shouldBindClusterAndKibanaDataDirectoriesAndKeepModelInNamedVolume() throws IOException {
        // given
        Map<String, Object> root = load(COMPOSE);
        Map<String, Object> volumes = map(root.get("volumes"));

        // then
        assertThat(volumes).containsOnlyKeys("tei-models");
        assertThat(map(volumes.get("tei-models")).get("name")).isEqualTo("elastiflix-local_tei-models");
        assertThat(service(root, "tei").get("volumes")).asList().containsExactly("tei-models:/data");
        assertThat(service(root, "tei-cpu").get("volumes")).asList().containsExactly("tei-models:/data");
        assertThat(service(root, "setup").get("volumes")).asList().containsExactly(
                "./.cluster/certs:/usr/share/elasticsearch/config/certs",
                "./elasticsearch/data:/elasticsearch-data",
                "./docker/setup.sh:/usr/local/bin/setup.sh:ro");
        for (String node : List.of("es01", "es02", "es03")) {
            assertThat(service(root, node).get("volumes")).asList().containsExactly(
                    "./.cluster/certs:/usr/share/elasticsearch/config/certs",
                    "./elasticsearch/data/" + node + ":/usr/share/elasticsearch/data");
        }
        assertThat(service(root, "kibana").get("volumes")).asList().containsExactly(
                "./.cluster/certs:/usr/share/kibana/config/certs",
                "./elasticsearch/data/kibana:/usr/share/kibana/data");
    }

    @Test
    @DisplayName("los servicios de una sola vez terminan y los demás esperan a que terminen bien")
    void shouldWaitForTheOneShotServicesToComplete() throws IOException {
        // given
        Map<String, Object> root = load(COMPOSE);

        // then
        assertThat(service(root, "setup")).doesNotContainKeys("healthcheck", ENVIRONMENT);
        for (String node : List.of("es01", "es02", "es03")) {
            assertThat(map(map(service(root, node).get("depends_on")).get("setup")).get("condition"))
                    .isEqualTo(COMPLETED);
        }
        assertThat(map(map(service(root, "kibana").get("depends_on")).get("es-apikey")).get("condition"))
                .isEqualTo(COMPLETED);
        assertThat(map(service(root, "es-apikey").get(ENVIRONMENT)))
                .containsKeys("ELASTIC_PASSWORD", "KIBANA_PASSWORD", "ES_PORT");
    }

    @Test
    @DisplayName("la licencia basic queda en el entorno de los nodos y los scripts montan como entrypoint")
    void shouldSetTheBasicLicenseAndTheOneShotEntrypoints() throws IOException {
        // given
        Map<String, Object> root = load(COMPOSE);
        Map<String, Object> node = map(service(root, "es01").get(ENVIRONMENT));

        // then
        assertThat(node.get("xpack.license.self_generated.type")).isEqualTo("${LICENSE:-basic}");
        assertThat(node.get("bootstrap.memory_lock")).isEqualTo("true");
        assertThat(service(root, "setup").get("user")).isEqualTo("0");
        assertThat(service(root, "es-apikey").get("user")).isEqualTo("0");
        assertThat(service(root, "setup").get("entrypoint")).asList()
                .containsExactly("bash", "/usr/local/bin/setup.sh");
        assertThat(service(root, "es-apikey").get("entrypoint")).asList()
                .containsExactly("bash", "/usr/local/bin/es-apikey.sh");
    }

    @Test
    @DisplayName("el override de arranque solo fija cluster.initial_master_nodes en los tres nodos")
    void shouldBootstrapInitialMastersOnTheThreeNodes() throws IOException {
        // given
        Map<String, Object> services = map(load(BOOTSTRAP).get(SERVICES));

        // then
        assertThat(services).containsOnlyKeys("es01", "es02", "es03");
        for (Object service : services.values()) {
            Map<String, Object> environment = map(map(service).get(ENVIRONMENT));
            assertThat(environment).containsOnlyKeys("cluster.initial_master_nodes");
            assertThat(environment.get("cluster.initial_master_nodes")).isEqualTo("es01,es02,es03");
        }
    }

    private static List<Object> portsOf(Map<String, Object> root, String name) {
        assertThat(service(root, name).get(PORTS)).asList().isNotEmpty();
        return service(root, name).get(PORTS) instanceof List<?> ports ? List.copyOf(ports) : List.of();
    }

    private static Map<String, Object> service(Map<String, Object> root, String name) {
        return map(at(root, SERVICES, name));
    }

    private static Map<String, Object> load(Path path) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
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
