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

REST endpoints are rooted at `/api`; OpenAPI is available at `/v3/api-docs`.
