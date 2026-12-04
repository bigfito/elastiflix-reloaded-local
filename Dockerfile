# Etapa 1: compilación con Maven Wrapper y extracción por capas de Spring Boot 4.2
FROM eclipse-temurin:25.0.5.1_2-jdk AS builder
WORKDIR /workspace

COPY pom.xml mvnw ./
COPY .mvn/ .mvn/
RUN chmod +x mvnw && ./mvnw -B -ntp enforcer:enforce dependency:go-offline

COPY elasticsearch/elastiflix-reloaded-mapping.json elasticsearch/elastiflix-reloaded-mapping.json
COPY src/main/ src/main/
RUN ./mvnw -B -ntp package -DskipTests \
    && cp target/elastiflix-reloaded-*.jar application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# Etapa 2: ejecución en JRE sin privilegios de root y con curl para el healthcheck del compose
FROM eclipse-temurin:25.0.5.1_2-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 1001 elastiflix \
    && useradd --system --uid 1001 --gid elastiflix --home-dir /app --no-create-home --shell /usr/sbin/nologin elastiflix

WORKDIR /app

COPY --from=builder --chown=elastiflix:elastiflix /workspace/extracted/dependencies/ ./
COPY --from=builder --chown=elastiflix:elastiflix /workspace/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=elastiflix:elastiflix /workspace/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=elastiflix:elastiflix /workspace/extracted/application/ ./

USER elastiflix:elastiflix
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["java", "-jar", "application.jar"]
