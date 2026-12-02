package com.bigfito.elastiflix.web.layout;

import com.bigfito.elastiflix.core.embedding.TeiEmbeddingService;
import com.bigfito.elastiflix.core.embedding.TeiHealth;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Salud del servidor de embeddings TEI para Actuator ({@code teiEmbedding}).
 *
 * <p>Cada consulta a {@code /actuator/health} hace una llamada a {@code GET /health} de TEI.</p>
 */
@Component("teiEmbeddingHealthIndicator")
public class TeiHealthIndicator implements HealthIndicator {

    private final TeiEmbeddingService tei;

    /**
     * Crea el indicador respaldado por la comprobación {@code GET /health} del servicio TEI.
     *
     * @param tei servicio de embeddings TEI activo
     */
    public TeiHealthIndicator(TeiEmbeddingService tei) {
        this.tei = tei;
    }

    /**
     * {@code UP} cuando {@code GET /health} responde 200; {@code DOWN} en caso contrario.
     *
     * @return estado para {@code GET /actuator/health}
     */
    @Override
    public Health health() {
        return healthOf(tei.checkHealth());
    }

    private static Health healthOf(TeiHealth status) {
        Health.Builder builder = status.healthy() ? Health.up() : Health.down();
        detail(builder, "provider", "tei");
        detail(builder, "url", status.url());
        detail(builder, "status", status.httpStatus());
        detail(builder, "errorCode", status.errorCode());
        return builder.build();
    }

    private static void detail(Health.Builder builder, String key, Object value) {
        if (value != null) {
            builder.withDetail(key, value);
        }
    }
}
