package com.bigfito.elastiflix.core.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Rechaza una CA ilegible antes de crear beans y, si es válida, enlaza su bundle.
 *
 * <p>{@code ApplicationContextRunner} no ejecuta este procesador. El mismo cargador corre otra vez desde
 * {@link ElasticsearchCaBundleConfiguration}.</p>
 */
public final class ElasticsearchCaEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        ElasticsearchCaCertificate.activate(environment);
    }
}
