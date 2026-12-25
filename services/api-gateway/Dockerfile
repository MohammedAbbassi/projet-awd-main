# syntax=docker/dockerfile:1
# ---- Build stage -----------------------------------------------------------
# Build context is the repository root so the parent POM is available.
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY services ./services

RUN mvn -B -pl services/api-gateway -am -DskipTests package

# ---- Runtime stage ---------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache curl
WORKDIR /app

COPY --from=build /workspace/services/api-gateway/target/api-gateway-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
