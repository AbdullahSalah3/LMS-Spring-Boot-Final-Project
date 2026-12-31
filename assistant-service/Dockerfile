FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode package

FROM eclipse-temurin:21-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10002 --create-home assistant
WORKDIR /app
COPY --from=build --chown=10002:10002 /workspace/target/assistant-service-0.0.1-SNAPSHOT.jar /app/assistant-service.jar
USER 10002
EXPOSE 8081
HEALTHCHECK --interval=15s --timeout=5s --retries=5 CMD curl --fail --silent http://localhost:8081/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/assistant-service.jar"]