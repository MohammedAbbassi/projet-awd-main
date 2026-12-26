# Startup Builder Service

Startup Builder is integrated with the Analytics platform in this repository.

## Runtime contract

| Component | Eureka ID / route | Port |
|---|---|---:|
| API Gateway | http://localhost:8080 | 8080 |
| Eureka Discovery | http://localhost:8761/eureka/ | 8761 |
| Startup Builder | startup-service | 8082 |
| Analytics | analytics-service | 8087 |
| Startup MySQL database | startup_builder_db / startup_app | 3308 (host) |
| RabbitMQ exchange | startup.domain.events | 5672 |

The Gateway forwards /api/**, /projects/** and /milestones/** to lb://startup-service. Swagger exposes the Startup OpenAPI document at /startup/v3/api-docs.

The existing Next.js page is /app/startup. It calls the Gateway using /api/projects, /api/ideas, /api/plans, /api/goals and /api/tasks; it uses the platform API URL (default http://localhost:8080). The demo session is deliberately not allowed to fake Startup or Analytics data: these routes require a JWT from the Identity service.

## Analytics event flow

After a Startup project is committed, the service publishes a JSON StartupProjectEvent to the durable topic exchange startup.domain.events, with routing key startup.project.created (and corresponding update/delete keys). The Analytics service binds analytics.project.created.queue to #.project.created on this exchange and ingests projectId, ownerId, projectName and occurredAt.

Publishing is best-effort after commit: a RabbitMQ outage is logged and does not undo a persisted project.

## Database isolation and configuration

Startup Builder owns startup_builder_db; Analytics owns analytics_db. Each service uses its own database user. The existing Compose stack injects SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD, SPRING_RABBITMQ_*, SERVER_PORT=8082 and the Eureka URL. No shared SQL schema is used.

## Build and test

From the repository root:

    .\mvnw.cmd -B -f Backend\startup-service\pom.xml test
    .\mvnw.cmd -B -f Backend\startup-service\pom.xml package

The test profile uses an isolated in-memory H2 database. The Compose runtime uses the dedicated MySQL database.

Start the stack from the repository root:

    docker compose config --quiet
    docker compose up -d --build