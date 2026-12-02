package com.bigfito.elastiflix.core.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.Map;

import com.bigfito.elastiflix.core.error.ConfigurationException;
import com.bigfito.elastiflix.core.error.ErrorCode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.SslBundleRegistry;
import org.springframework.boot.ssl.pem.PemContent;
import org.springframework.boot.ssl.pem.PemSslStore;
import org.springframework.boot.ssl.pem.PemSslStoreBundle;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Environment;
import org.springframework.core.env.MapPropertySource;

/**
 * Carga el PEM de la CA propia y lo publica como bundle del cliente de Elasticsearch.
 *
 * <p>Sin ruta, no registra nada: el cliente sigue confiando en las CA de la JVM. La ruta se resuelve con
 * {@link Path#of(String, String...)}, así que una letra de unidad, las barras de Windows y los espacios del
 * directorio no pasan por un {@code ResourceLoader}.</p>
 */
public final class ElasticsearchCaCertificate {

    /** Propiedad tipada, alimentada por {@code ELASTICSEARCH_CA_CERT}. */
    public static final String PROPERTY = "elastiflix.elasticsearch.ca-certificate";

    /** Propiedad de Spring Boot que elige el bundle del cliente. */
    public static final String BUNDLE_PROPERTY = "spring.elasticsearch.restclient.ssl.bundle";

    /** Nombre del bundle que se registra solo cuando hay una CA propia. */
    public static final String BUNDLE_NAME = "elastiflix-elasticsearch";

    private static final String SOURCE_NAME = "elastiflixCaCertificate";

    private static final Logger LOG = LoggerFactory.getLogger(ElasticsearchCaCertificate.class);

    private ElasticsearchCaCertificate() {
    }

    /**
     * Valida la CA y enlaza el bundle del cliente. Una ruta en blanco no cambia nada.
     *
     * @param environment entorno ya cargado, antes de crear el cliente
     */
    static void activate(ConfigurableEnvironment environment) {
        if (environment.getPropertySources().contains(SOURCE_NAME)) {
            return;
        }
        String raw = environment.getProperty(PROPERTY);
        if (raw == null || raw.isBlank()) {
            return;
        }
        load(raw);
        environment.getPropertySources().addFirst(new MapPropertySource(SOURCE_NAME, Map.of(
                BUNDLE_PROPERTY, BUNDLE_NAME)));
        LOG.info("El cliente de Elasticsearch confiará en la CA de ELASTICSEARCH_CA_CERT");
    }

    /**
     * Registra el bundle si la propiedad trae una ruta. La verificación de hostname no se toca.
     *
     * @param registry    registro de bundles de Spring Boot
     * @param environment entorno del que se lee la ruta
     */
    static void register(SslBundleRegistry registry, Environment environment) {
        String raw = environment.getProperty(PROPERTY);
        if (raw != null && !raw.isBlank()) {
            registry.registerBundle(BUNDLE_NAME, load(raw));
        }
    }

    private static SslBundle load(String raw) {
        Path path = pathOf(raw.strip());
        requireReadableFile(path);
        return SslBundle.of(new PemSslStoreBundle(null, trustStore(path)));
    }

    private static Path pathOf(String location) {
        try {
            return Path.of(location);
        } catch (InvalidPathException exception) {
            throw new ConfigurationException(ErrorCode.INVALID_CA_CERTIFICATE, exception);
        }
    }

    private static void requireReadableFile(Path path) {
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new ConfigurationException(ErrorCode.INVALID_CA_CERTIFICATE);
        }
    }

    private static PemSslStore trustStore(Path path) {
        try {
            List<X509Certificate> certificates = PemContent.load(path).getCertificates();
            if (certificates == null || certificates.isEmpty()) {
                throw new ConfigurationException(ErrorCode.INVALID_CA_CERTIFICATE);
            }
            return PemSslStore.of(certificates, null);
        } catch (IOException | IllegalStateException exception) {
            throw new ConfigurationException(ErrorCode.INVALID_CA_CERTIFICATE, exception);
        }
    }
}
