package com.bigfito.elastiflix.core.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLPeerUnverifiedException;

import com.bigfito.elastiflix.core.config.ElasticsearchCaBundleConfiguration;
import com.bigfito.elastiflix.core.config.ElasticsearchCaCertificate;
import com.bigfito.elastiflix.core.error.ConfigurationException;
import com.bigfito.elastiflix.core.error.ErrorCode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;

import co.elastic.clients.elasticsearch.ElasticsearchClient;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.elasticsearch.autoconfigure.ElasticsearchProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * El cliente autoconfigurado confía en la CA indicada y mantiene la verificación del nombre.
 */
class ElasticsearchCaClientTest {

    private static final String STORE_PIN = "changeit";

    private static final String INFO_JSON = """
            {"name":"nodo","cluster_name":"elastiflix-test","cluster_uuid":"uuid",\
            "version":{"number":"9.5.7","build_flavor":"default","build_type":"tar",\
            "build_hash":"0000000","build_date":"2026-01-01T00:00:00.000Z","build_snapshot":false,\
            "lucene_version":"10.0.0","minimum_wire_compatibility_version":"8.0.0",\
            "minimum_index_compatibility_version":"8.0.0"},"tagline":"You Know, for Search"}""";

    @TempDir
    static Path tempDir;

    private static ExecutorService executor;

    private static final List<HttpsServer> SERVERS = new ArrayList<>();

    private static Path trustedCertificate;

    private static int trustedPort;

    private static int otherPort;

    @BeforeAll
    static void startServers() throws IOException, InterruptedException, GeneralSecurityException {
        Path spaced = Files.createDirectories(tempDir.resolve("certificados con espacios"));
        trustedCertificate = spaced.resolve("ca.crt");
        Path otherCertificate = tempDir.resolve("otro-host.crt");
        generate("loopback", "CN=localhost", "SAN=IP:127.0.0.1,DNS:localhost",
                tempDir.resolve("loopback.p12"), trustedCertificate);
        generate("other", "CN=otro-host.invalid", "SAN=DNS:otro-host.invalid",
                tempDir.resolve("other.p12"), otherCertificate);
        executor = Executors.newCachedThreadPool();
        trustedPort = listen(tempDir.resolve("loopback.p12"));
        otherPort = listen(tempDir.resolve("other.p12"));
    }

    @AfterAll
    static void stopServers() {
        for (HttpsServer server : SERVERS) {
            server.stop(0);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("sin CA propia el handshake falla: solo se confía en las CA del sistema")
    void shouldRejectTheHandshakeWhenNoCaIsConfigured() {
        // when
        client(trustedPort, null).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(ssl(context).isVerifyHostname()).isTrue();
            assertThat(ssl(context).getBundle()).isNullOrEmpty();

            // then
            Throwable thrown = catchThrowable(() -> readInfo(context.getBean(ElasticsearchClient.class)));
            assertThat(hasCause(thrown, SSLHandshakeException.class)).isTrue();
        });
    }

    @Test
    @DisplayName("con la CA en una ruta con espacios, info() lee la versión simulada")
    void shouldReadClusterInfoWhenTheCaPathContainsSpaces() {
        // given
        String location = "  " + trustedCertificate.toAbsolutePath() + "  ";

        // when
        client(trustedPort, location).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(ssl(context).isVerifyHostname()).isTrue();
            assertThat(ssl(context).getBundle()).isEqualTo(ElasticsearchCaCertificate.BUNDLE_NAME);

            // then
            assertThat(readInfo(context.getBean(ElasticsearchClient.class)).version().number()).isEqualTo("9.5.7");
        });
    }

    @Test
    @DisplayName("la CA de otro nombre no apaga la verificación de hostname")
    void shouldRejectTheHostWhenTheCertificateNameDoesNotMatch() {
        // given
        String location = tempDir.resolve("otro-host.crt").toAbsolutePath().toString();

        // when
        client(otherPort, location).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(ssl(context).isVerifyHostname()).isTrue();
            Throwable thrown = catchThrowable(() -> readInfo(context.getBean(ElasticsearchClient.class)));

            // then
            assertThat(hostnameWasRejected(thrown)).isTrue();
        });
    }

    @Test
    @DisplayName("una ruta en blanco no instala un bundle")
    void shouldIgnoreABlankCaCertificate() {
        // when / then
        client(trustedPort, "   ").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(ssl(context).getBundle()).isNullOrEmpty();
            assertThat(ssl(context).isVerifyHostname()).isTrue();
        });
    }

    @Test
    @DisplayName("un archivo inexistente, un directorio, un PEM vacío o inválido fallan con EFX-CFG-007")
    void shouldRejectAnUnusableCaInTheApplicationContext() throws IOException {
        // given
        Path empty = tempDir.resolve("vacio.crt");
        Path garbage = tempDir.resolve("basura.crt");
        Files.write(empty, new byte[0]);
        Files.writeString(garbage, "esto no es un certificado\n");

        // then
        assertRejected(tempDir.resolve("ausente.crt").toString());
        assertRejected(tempDir.toString());
        assertRejected(empty.toString());
        assertRejected(garbage.toString());
        assertRejected(invalidPath());
    }

    private static void assertRejected(String location) {
        client(9, location).run(context -> {
            assertThat(context).hasFailed();
            assertThat(configuration(context.getStartupFailure()).errorCode())
                    .isEqualTo(ErrorCode.INVALID_CA_CERTIFICATE);
        });
    }

    private static ApplicationContextRunner client(int port, String caCertificate) {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withUserConfiguration(CaClientContext.class)
                .withPropertyValues(
                        "spring.elasticsearch.uris=https://127.0.0.1:" + port,
                        "spring.elasticsearch.api-key=test-key",
                        "spring.elasticsearch.connection-timeout=5s",
                        "spring.elasticsearch.socket-timeout=5s",
                        "management.health.elasticsearch.enabled=false");
        if (caCertificate == null) {
            return runner;
        }
        return runner.withPropertyValues("elastiflix.elasticsearch.ca-certificate=" + caCertificate);
    }

    private static ElasticsearchProperties.Restclient.Ssl ssl(
            org.springframework.context.ConfigurableApplicationContext context) {
        return context.getBean(ElasticsearchProperties.class).getRestclient().getSsl();
    }

    private static co.elastic.clients.elasticsearch.core.InfoResponse readInfo(ElasticsearchClient client) {
        try {
            return client.info();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static boolean hasCause(Throwable thrown, Class<? extends Throwable> type) {
        Throwable current = thrown;
        while (current != null) {
            if (type.isInstance(current)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static boolean hostnameWasRejected(Throwable thrown) {
        Throwable current = thrown;
        while (current != null) {
            if (current instanceof SSLPeerUnverifiedException || mentionsHost(current.getMessage())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static boolean mentionsHost(String message) {
        if (message == null) {
            return false;
        }
        String lower = message.toLowerCase(Locale.ROOT);
        return lower.contains("hostname") || lower.contains("subject alternative")
                || message.contains("otro-host.invalid");
    }

    private static ConfigurationException configuration(Throwable thrown) {
        Throwable current = thrown;
        while (current != null) {
            if (current instanceof ConfigurationException configuration) {
                return configuration;
            }
            current = current.getCause();
        }
        throw new AssertionError("no hubo ConfigurationException", thrown);
    }

    private static String invalidPath() {
        if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
            return "C:\\ca|no.crt";
        }
        return "ca\u0000.crt";
    }

    private static void generate(String alias, String dname, String san, Path store, Path certificate)
            throws IOException, InterruptedException {
        run(List.of("-genkeypair", "-alias", alias, "-keyalg", "RSA", "-keysize", "2048", "-validity", "365",
                "-storetype", "PKCS12", "-keystore", store.toString(), "-storepass", STORE_PIN,
                "-dname", dname, "-ext", san, "-noprompt"));
        run(List.of("-exportcert", "-rfc", "-alias", alias, "-keystore", store.toString(),
                "-storepass", STORE_PIN, "-file", certificate.toString()));
    }

    private static void run(List<String> arguments) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(keytool().toString());
        command.addAll(arguments);
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (process.waitFor() != 0) {
            throw new IllegalStateException("keytool terminó con error: " + output);
        }
    }

    private static Path keytool() {
        String fileName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")
                ? "keytool.exe" : "keytool";
        return Path.of(System.getProperty("java.home"), "bin", fileName);
    }

    private static int listen(Path keyStore) throws IOException, GeneralSecurityException {
        HttpsServer server = HttpsServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(sslContext(keyStore)));
        server.createContext("/", ElasticsearchCaClientTest::reply);
        server.setExecutor(executor);
        server.start();
        SERVERS.add(server);
        return server.getAddress().getPort();
    }

    private static SSLContext sslContext(Path keyStore) throws IOException, GeneralSecurityException {
        KeyStore keys = KeyStore.getInstance("PKCS12");
        try (InputStream input = Files.newInputStream(keyStore)) {
            keys.load(input, STORE_PIN.toCharArray());
        }
        KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        factory.init(keys, STORE_PIN.toCharArray());
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(factory.getKeyManagers(), null, null);
        return context;
    }

    private static void reply(HttpExchange exchange) throws IOException {
        byte[] body = INFO_JSON.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("X-Elastic-Product", "Elasticsearch");
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(HttpsURLConnection.HTTP_OK, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    /**
     * Autoconfiguración del cliente, sin el escaneo de {@code core} que recogería dobles de otras pruebas.
     */
    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @ConfigurationPropertiesScan("com.bigfito.elastiflix.core.config")
    @Import({ElasticsearchJsonConfig.class, ElasticsearchCaBundleConfiguration.class})
    static class CaClientContext {
    }
}
