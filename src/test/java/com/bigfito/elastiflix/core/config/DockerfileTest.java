package com.bigfito.elastiflix.core.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fija el contrato de {@code Dockerfile} y {@code .dockerignore} sin requerir el demonio de Docker.
 */
class DockerfileTest {

    private static final Path DOCKERFILE = Path.of("Dockerfile");

    private static final Path DOCKERIGNORE = Path.of(".dockerignore");

    @Test
    @DisplayName("Dockerfile usa dos etapas con tags fijos de eclipse-temurin 25, capas de Boot y usuario no root")
    void shouldDefineTwoStageLayeredImageWithPinnedTagsAndNonRootUser() throws IOException {
        // given
        String content = Files.readString(DOCKERFILE, StandardCharsets.UTF_8);
        List<String> fromLines = content.lines()
                .map(String::strip)
                .filter(line -> line.startsWith("FROM "))
                .toList();

        // then
        assertThat(fromLines).hasSize(2);
        assertThat(fromLines.get(0)).startsWith("FROM eclipse-temurin:25.").contains("-jdk AS builder");
        assertThat(fromLines.get(1)).startsWith("FROM eclipse-temurin:25.").endsWith("-jre");
        assertThat(content).doesNotContain(":latest", "HEALTHCHECK");

        int goOfflineIndex = content.indexOf("dependency:go-offline");
        int copySourceIndex = content.indexOf("COPY src/main/");
        assertThat(goOfflineIndex).isPositive().isLessThan(copySourceIndex);

        assertThat(content)
                .contains("./mvnw -B -ntp package -DskipTests")
                .contains("java -Djarmode=tools -jar application.jar extract --layers --destination extracted")
                .contains("/extracted/dependencies/")
                .contains("/extracted/spring-boot-loader/")
                .contains("/extracted/snapshot-dependencies/")
                .contains("/extracted/application/")
                .contains("WORKDIR /app")
                .contains("USER elastiflix:elastiflix")
                .contains("EXPOSE 8080")
                .contains("-XX:MaxRAMPercentage=75.0");
    }

    @Test
    @DisplayName(".dockerignore excluye secretos, .cluster, trabajo local, datos y pruebas sin excluir .env.example")
    void shouldExcludeSecretsClusterAndNonRuntimeDirectoriesInDockerignore() throws IOException {
        // given
        List<String> lines = Files.readAllLines(DOCKERIGNORE, StandardCharsets.UTF_8).stream()
                .map(String::strip)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();

        // then
        assertThat(lines).contains(
                ".env",
                ".env.*",
                "!.env.example",
                ".cluster/",
                "viabilidad-local/",
                "target/",
                ".git/",
                ".idea/",
                ".vscode/",
                "*.iml",
                "node_modules/",
                "src/test/",
                "data/",
                "data-quality/",
                "docs/",
                "design/",
                "eval/");
    }
}
