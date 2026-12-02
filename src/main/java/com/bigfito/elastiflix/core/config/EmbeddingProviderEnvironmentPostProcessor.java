package com.bigfito.elastiflix.core.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Impide arrancar si {@code elastiflix.embedding.provider} contiene un valor desconocido o vacío.
 *
 * <p>Corre antes de crear beans para que un proveedor inválido falle con {@code EFX-CFG-005} en lugar de
 * producir una dependencia insatisfecha de {@code EmbeddingService}.</p>
 */
public final class EmbeddingProviderEnvironmentPostProcessor implements EnvironmentPostProcessor {

    /** Propiedad que selecciona el proveedor de embeddings. */
    static final String PROVIDER_PROPERTY = "elastiflix.embedding.provider";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.containsProperty(PROVIDER_PROPERTY)) {
            EmbeddingProvider.from(environment.getProperty(PROVIDER_PROPERTY));
        }
    }
}
