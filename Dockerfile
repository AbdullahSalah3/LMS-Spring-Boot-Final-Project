FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode package

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 --create-home lms
WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/target/lms-service-0.0.1-SNAPSHOT.jar /app/lms-service.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/lms-service.jar"]