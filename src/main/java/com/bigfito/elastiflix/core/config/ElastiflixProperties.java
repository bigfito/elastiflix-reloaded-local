package com.bigfito.elastiflix.core.config;

import java.net.URI;
import java.time.Duration;

import com.bigfito.elastiflix.core.error.ConfigurationException;
import com.bigfito.elastiflix.core.error.ErrorCode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración de la demo bajo el prefijo {@code elastiflix}.
 *
 * <p>Los grupos que no vienen en el entorno usan el mismo valor por defecto que {@code application.yml}.
 * Los de calibración de documentos en EIS no están en el YAML: {@link DefaultValue} crea el grupo con los
 * valores calibrados.</p>
 *
 * <p>{@link Validated} comprueba al enlazar que {@code index.alias} e {@code inference.id} no queden en
 * blanco. Su constructor compacto ya los rellena con el valor de la demo, así que la restricción deja escrito
 * ese invariante y lo vigila si el relleno cambia. La URL no lleva {@code @NotBlank}: la rechaza vacía
 * {@code ElasticsearchCredentialsEnvironmentPostProcessor} con {@code EFX-CFG-001} antes de enlazar, y los
 * contextos de prueba que enlazan estas propiedades sin URL (el relleno de {@code null}) tienen que seguir
 * arrancando.</p>
 *
 * <p>{@code elasticsearch} documenta la URL, la API key y la CA. El cliente usa {@code spring.elasticsearch.*}
 * para la URL y la clave; la CA, si viene, la aplica {@link ElasticsearchCaCertificate}. {@code bootstrap}
 * lo lee {@code CatalogBootstrapRunner} con {@code @ConditionalOnProperty}.</p>
 *
 * @param elasticsearch URL, API key y ruta opcional de la CA
 * @param index         nombre del alias del catálogo
 * @param inference     id del endpoint de embeddings de Elasticsearch
 * @param ingest        lote de escritura de la carga
 * @param poster        prefijo del CDN de pósters
 * @param bootstrap     si la migración a alias debe ejecutarse
 * @param embedding     proveedor, etiqueta visible y parámetros de vectorización
 */
@ConfigurationProperties(prefix = "elastiflix")
@Validated
public record ElastiflixProperties(
        Elasticsearch elasticsearch,
        @Valid Index index,
        @Valid Inference inference,
        Ingest ingest,
        Poster poster,
        Bootstrap bootstrap,
        @DefaultValue Embedding embedding) {

    /**
     * Rellena los grupos ausentes para que el contexto de prueba de core también arranque.
     */
    public ElastiflixProperties {
        elasticsearch = elasticsearch == null ? new Elasticsearch("", "", "") : elasticsearch;
        index = index == null ? Index.fallback() : index;
        inference = inference == null ? Inference.fallback() : inference;
        ingest = ingest == null ? Ingest.fallback() : ingest;
        poster = poster == null ? Poster.fallback() : poster;
        bootstrap = bootstrap == null ? Bootstrap.fallback() : bootstrap;
        embedding = embedding == null ? Embedding.fallback() : embedding;
    }

    /**
     * Dirección del proyecto, su API key y la ruta opcional de la CA.
     *
     * @param url           valor de {@code ELASTICSEARCH_URL}
     * @param apiKey        valor de {@code ELASTICSEARCH_API_KEY}
     * @param caCertificate ruta PEM de {@code ELASTICSEARCH_CA_CERT}, o vacía
     */
    public record Elasticsearch(String url, String apiKey, String caCertificate) {

        /**
         * Trata una ruta ausente como vacía y le quita los espacios de los extremos.
         */
        public Elasticsearch {
            caCertificate = caCertificate == null ? "" : caCertificate.strip();
        }

        /**
         * Indica si hay una CA propia configurada.
         *
         * @return {@code true} cuando la ruta no está en blanco
         */
        public boolean hasCaCertificate() {
            return !caCertificate.isBlank();
        }

        /**
         * No incluye la API key. Un log de esta propiedad solo ve la máscara.
         *
         * @return la URL y {@code ****} en lugar de la clave
         */
        @Override
        public String toString() {
            return "Elasticsearch[url=" + url + ", apiKey=****]";
        }
    }

    /**
     * Nombre lógico del catálogo.
     *
     * @param alias alias o, antes de la migración, índice concreto
     */
    public record Index(@NotBlank String alias) {

        private static final String DEFAULT_ALIAS = "elastiflix-reloaded";

        /**
         * Usa el alias de la demo cuando la propiedad no viene.
         */
        public Index {
            if (alias == null || alias.isBlank()) {
                alias = DEFAULT_ALIAS;
            }
        }

        /**
         * Alias por defecto de la demo.
         *
         * @return el alias {@code elastiflix-reloaded}
         */
        public static Index fallback() {
            return new Index(DEFAULT_ALIAS);
        }
    }

    /**
     * Endpoint de inferencia de Elasticsearch.
     *
     * @param id id del modelo, por ejemplo {@code .jina-embeddings-v5-omni-small}
     */
    public record Inference(@NotBlank String id) {

        private static final String DEFAULT_ID = ".jina-embeddings-v5-omni-small";

        /**
         * Usa el modelo de la demo cuando la propiedad no viene.
         */
        public Inference {
            if (id == null || id.isBlank()) {
                id = DEFAULT_ID;
            }
        }

        /**
         * Id de inferencia por defecto.
         *
         * @return el endpoint de la demo
         */
        public static Inference fallback() {
            return new Inference(DEFAULT_ID);
        }
    }

    /**
     * Lote de escritura de una carga de archivo.
     *
     * <p>El tamaño máximo del archivo no se configura: son 25 MB fijos en {@code FileChecker.MAX_FILE_SIZE}
     * (paquete {@code ingest}).</p>
     *
     * @param batchSize documentos por lote de escritura
     */
    public record Ingest(int batchSize) {

        private static final int DEFAULT_BATCH_SIZE = 100;

        /**
         * Completa un lote que no vino en la configuración.
         */
        public Ingest {
            if (batchSize <= 0) {
                batchSize = DEFAULT_BATCH_SIZE;
            }
        }

        /**
         * Lotes de 100, como el plan.
         *
         * @return lote por defecto
         */
        public static Ingest fallback() {
            return new Ingest(0);
        }
    }

    /**
     * Prefijo público de las imágenes de TMDB.
     *
     * @param baseUrl URL sin el {@code poster_path}
     */
    public record Poster(String baseUrl) {

        private static final String DEFAULT_BASE_URL = "https://image.tmdb.org/t/p/w342";

        /**
         * Usa el CDN de TMDB cuando la propiedad no viene.
         */
        public Poster {
            if (baseUrl == null || baseUrl.isBlank()) {
                baseUrl = DEFAULT_BASE_URL;
            }
        }

        /**
         * URL de pósters por defecto.
         *
         * @return el CDN w342 de TMDB
         */
        public static Poster fallback() {
            return new Poster(DEFAULT_BASE_URL);
        }
    }

    /**
     * Interruptor de la migración a alias. En el YAML queda en falso.
     *
     * @param enabled {@code true} solo en el comando que convierte un índice concreto en alias
     */
    public record Bootstrap(boolean enabled) {

        /**
         * La migración no corre sola.
         *
         * @return interruptor apagado
         */
        public static Bootstrap fallback() {
            return new Bootstrap(false);
        }
    }

    /**
     * Selección del proveedor de embeddings, nombre visible del modelo y ajustes por proveedor.
     *
     * <p>La calibración de EIS dejó los documentos en {@code ingest} y sin prefijo: esos dos literales viven
     * solo en {@link #DEFAULT_DOCUMENT_INPUT_TYPE} y {@link #DEFAULT_DOCUMENT_PREFIX}, y los usan el
     * {@link DefaultValue} del enlace y el constructor manual.</p>
     *
     * @param provider          proveedor activo: {@code eis} (por defecto) o {@code tei}
     * @param modelLabel        nombre del modelo mostrado en la interfaz
     * @param documentInputType {@code input_type} de los documentos en EIS; vacío significa no enviarlo
     * @param documentPrefix    texto que se antepone a la sinopsis en EIS; vacío significa no anteponer nada
     * @param tei               ajustes del cliente HTTP de Text Embeddings Inference
     */
    public record Embedding(
            @DefaultValue(DEFAULT_PROVIDER) String provider,
            @DefaultValue(DEFAULT_MODEL_LABEL) String modelLabel,
            @DefaultValue(DEFAULT_DOCUMENT_INPUT_TYPE) String documentInputType,
            @DefaultValue(DEFAULT_DOCUMENT_PREFIX) String documentPrefix,
            @DefaultValue Tei tei) {

        /** Proveedor predeterminado (Elastic Inference Service). */
        public static final String DEFAULT_PROVIDER = "eis";

        /** Nombre visible predeterminado del modelo, sin el punto inicial del endpoint de EIS. */
        public static final String DEFAULT_MODEL_LABEL = "jina-embeddings-v5-omni-small";

        /** {@code input_type} calibrado para las sinopsis en EIS. */
        public static final String DEFAULT_DOCUMENT_INPUT_TYPE = "ingest";

        /** Prefijo calibrado para las sinopsis en EIS: ninguno. */
        public static final String DEFAULT_DOCUMENT_PREFIX = "";

        /**
         * Valida el proveedor y aplica los valores predeterminados a los campos ausentes.
         */
        public Embedding {
            provider = EmbeddingProvider.from(provider).id();
            if (modelLabel == null || modelLabel.isBlank()) {
                modelLabel = DEFAULT_MODEL_LABEL;
            } else {
                modelLabel = modelLabel.strip();
            }
            if (documentInputType == null) {
                documentInputType = DEFAULT_DOCUMENT_INPUT_TYPE;
            }
            if (documentPrefix == null) {
                documentPrefix = DEFAULT_DOCUMENT_PREFIX;
            }
            tei = tei == null ? Tei.fallback() : tei;
        }

        /**
         * Configuración predeterminada de embeddings ({@code eis} y etiqueta Jina).
         *
         * @return grupo con valores por defecto
         */
        public static Embedding fallback() {
            return new Embedding(null, null, null, null, null);
        }

        /**
         * Indica si el proveedor activo es Elastic Inference Service ({@code eis}).
         *
         * @return {@code true} cuando el proveedor es {@code eis}
         */
        public boolean isEis() {
            return EmbeddingProvider.EIS.id().equals(provider);
        }

        /**
         * Indica si el proveedor activo es Text Embeddings Inference ({@code tei}).
         *
         * @return {@code true} cuando el proveedor es {@code tei}
         */
        public boolean isTei() {
            return EmbeddingProvider.TEI.id().equals(provider);
        }
    }

    /**
     * Parámetros del cliente HTTP para Text Embeddings Inference (TEI).
     *
     * @param url              URL base del servidor TEI, por ejemplo {@code http://127.0.0.1:8085}
     * @param queryInstruction instrucción de recuperación antepuesta a cada consulta
     * @param connectTimeout   tiempo máximo para establecer conexión TCP
     * @param responseTimeout  tiempo máximo de espera por respuesta HTTP
     */
    public record Tei(
            @DefaultValue(DEFAULT_URL) String url,
            @DefaultValue(DEFAULT_QUERY_INSTRUCTION) String queryInstruction,
            @DefaultValue("5s") Duration connectTimeout,
            @DefaultValue("30s") Duration responseTimeout) {

        /** URL local predeterminada del contenedor TEI. */
        public static final String DEFAULT_URL = "http://127.0.0.1:8085";

        /** Instrucción de consulta medida con Qwen3-Embedding-0.6B en el estudio local. */
        public static final String DEFAULT_QUERY_INSTRUCTION =
                "Given a web search query, retrieve relevant passages that answer the query";

        /** Tiempo de espera de conexión predeterminado. */
        public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);

        /** Tiempo de espera de respuesta predeterminado. */
        public static final Duration DEFAULT_RESPONSE_TIMEOUT = Duration.ofSeconds(30);

        /**
         * Normaliza la URL, aplica valores por defecto y rechaza URLs o tiempos inválidos.
         */
        public Tei {
            url = normalizeUrl(url);
            if (queryInstruction == null || queryInstruction.isBlank()) {
                queryInstruction = DEFAULT_QUERY_INSTRUCTION;
            } else {
                queryInstruction = queryInstruction.strip();
            }
            connectTimeout = positiveDuration(connectTimeout, DEFAULT_CONNECT_TIMEOUT);
            responseTimeout = positiveDuration(responseTimeout, DEFAULT_RESPONSE_TIMEOUT);
        }

        /**
         * Configuración predeterminada de TEI.
         *
         * @return grupo con URL local, instrucción I1 y tiempos por defecto
         */
        public static Tei fallback() {
            return new Tei(null, null, null, null);
        }

        private static String normalizeUrl(String rawUrl) {
            String candidate = rawUrl == null || rawUrl.isBlank() ? DEFAULT_URL : stripTrailingSlash(rawUrl.strip());
            URI parsed = parseUri(candidate);
            String scheme = parsed.getScheme();
            boolean httpScheme = "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
            if (!httpScheme || parsed.getHost() == null || parsed.getHost().isBlank()) {
                throw new ConfigurationException(ErrorCode.INVALID_TEI_CONFIG);
            }
            return candidate;
        }

        private static URI parseUri(String value) {
            try {
                return URI.create(value);
            } catch (IllegalArgumentException exception) {
                throw new ConfigurationException(ErrorCode.INVALID_TEI_CONFIG, exception);
            }
        }

        private static String stripTrailingSlash(String value) {
            int end = value.length();
            while (end > 0 && value.charAt(end - 1) == '/') {
                end--;
            }
            return value.substring(0, end);
        }

        private static Duration positiveDuration(Duration value, Duration fallback) {
            Duration resolved = value == null ? fallback : value;
            if (resolved.isZero() || resolved.isNegative()) {
                throw new ConfigurationException(ErrorCode.INVALID_TEI_CONFIG);
            }
            return resolved;
        }
    }
}
