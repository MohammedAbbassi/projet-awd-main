# syntax=docker/dockerfile:1
# ---- Build stage -----------------------------------------------------------
# Build context is the repository root so the parent POM is available.
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY Backend/analytics-service ./Backend/analytics-service

RUN mvn -B -f Backend/analytics-service/pom.xml -DskipTests package

# ---- Runtime stage ---------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache curl
WORKDIR /app

COPY --from=build /workspace/Backend/analytics-service/target/analytics-service-*.jar app.jar

EXPOSE 8087
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
