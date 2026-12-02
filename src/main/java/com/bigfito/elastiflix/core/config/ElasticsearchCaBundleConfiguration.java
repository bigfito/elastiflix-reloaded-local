package com.bigfito.elastiflix.core.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.autoconfigure.ssl.SslBundleRegistrar;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Environment;

/**
 * Publica el bundle de la CA en el contexto, también cuando no corre {@code spring.factories}.
 *
 * <p>El postprocesador escribe {@code spring.elasticsearch.restclient.ssl.bundle} antes de que el cliente
 * se cree. No asigna {@code verify-hostname}: el valor por defecto de Spring Boot sigue en {@code true}.</p>
 */
@Configuration(proxyBeanMethods = false)
public class ElasticsearchCaBundleConfiguration {

    /**
     * Valida la ruta y selecciona el bundle si {@code elastiflix.elasticsearch.ca-certificate} tiene texto.
     *
     * @return postprocesador que corre antes de los beans del cliente
     */
    @Bean
    static BeanFactoryPostProcessor elasticsearchCaBundleSelector() {
        return ElasticsearchCaBundleConfiguration::selectBundle;
    }

    /**
     * Entrega el PEM ya validado al registro de bundles de Spring Boot.
     *
     * @param environment entorno con la ruta de la CA
     * @return registro que no hace nada cuando la ruta está en blanco
     */
    @Bean
    SslBundleRegistrar elasticsearchCaBundleRegistrar(Environment environment) {
        return registry -> ElasticsearchCaCertificate.register(registry, environment);
    }

    private static void selectBundle(ConfigurableListableBeanFactory factory) {
        ElasticsearchCaCertificate.activate(factory.getBean(ConfigurableEnvironment.class));
    }
}
