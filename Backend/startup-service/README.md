# Startup Builder Service (Backend module)

Spring Boot microservice for startup projects, ideas, plans, goals and tasks.

## Build and test

From the repository root:

```powershell
.\mvnw.cmd -f Backend\startup-service\pom.xml test
.\mvnw.cmd -f Backend\startup-service\pom.xml clean package
```

## Local run

```powershell
.\mvnw.cmd -f Backend\startup-service\pom.xml spring-boot:run
```

Default port: `8085`. Eureka URL defaults to `http://localhost:8761/eureka/`.

For local development, RabbitMQ defaults to localhost:5672 with guest / guest. Override with SPRING_RABBITMQ_HOST, SPRING_RABBITMQ_PORT, SPRING_RABBITMQ_USERNAME, and SPRING_RABBITMQ_PASSWORD when needed. In Docker Compose, the service uses a dedicated non-guest account supplied through .env, because RabbitMQ restricts the built-in guest account to loopback connections.

REST endpoints are rooted at `/api`; OpenAPI is available at `/v3/api-docs`.
