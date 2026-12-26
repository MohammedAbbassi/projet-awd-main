# Startup Builder Service

A Java 21 / Spring Boot microservices project for managing startup projects and their associated ideas, plans, goals, and tasks.

## Architecture

The runnable deployment in this repository contains three Spring Boot applications and RabbitMQ:

| Component | Technology | Local port | Responsibility |
|---|---|---:|---|
| Startup Builder Service | Spring Boot 3.4.5, Spring MVC, Spring Data JPA | 8085 | REST API and project-domain persistence |
| Eureka Server | Spring Boot 3.4.5, Netflix Eureka Server | 8761 | Service registration and discovery |
| API Gateway | Spring Cloud Gateway, Eureka client, LoadBalancer, Resilience4j | 8080 | Single HTTP entry point, service routing, circuit-breaker fallback |
| RabbitMQ | RabbitMQ 3.13 Management | 5673 AMQP / 15673 UI | Asynchronous project-domain events |
| H2 | H2 file database | embedded | Local persistence for Startup Builder Service |

### Request and event flow

1. A client calls the API Gateway on port 8080.
2. The Gateway discovers `STARTUP-BUILDER-SERVICE` through Eureka and forwards the request to the service on port 8085.
3. Startup Builder Service stores project data with Spring Data JPA and H2.
4. After a project transaction commits, `StartupProjectEventRelay` publishes its event to the durable RabbitMQ exchange `startup.domain.events`.
5. The routing key follows `startup.project.<action>` (for example, `startup.project.created`). The durable queue `startup.project.events` is bound with `startup.project.#`; `StartupProjectEventConsumer` receives and logs the event.

The Gateway exposes a direct `/api/**` route and a prefixed `/STARTUP-BUILDER/**` route that rewrites to the service's `/api/**` endpoints. OpenAPI is also routed through `/STARTUP-BUILDER/v3/api-docs`.

### Repository scope

The runnable components are the root Startup Builder Service, `eureka-server/`, and `api-gateway/`, orchestrated with the root `docker-compose.yml`. The `Backend/*` folders are reserved placeholders (currently `.gitkeep` files only); they are not deployed by this Compose file. `Frontend/` is also a placeholder.

## Requirements

- JDK 21 (the root service, Eureka Server, and API Gateway POMs target Java 21).
- Docker Desktop with the Docker Engine running, for the complete containerized stack.
- Windows PowerShell for the commands below.
- The Maven Wrapper is provided at the repository root; use it instead of requiring a global Maven installation.

Check Java:

```powershell
java -version
$env:JAVA_HOME
```

## Run the complete stack with Docker Compose

1. From this repository root, create the local environment file:

```powershell
Copy-Item .env.example .env
```

2. Edit `.env` and set a private Docker RabbitMQ username and a long password. Keep the dedicated non-guest account: the built-in `guest` account is restricted to loopback clients and cannot be used by the Startup Builder container over the Compose network. Do not commit `.env`; commit only the safe template `.env.example`.

3. Validate Compose configuration and start the services:

```powershell
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

View logs:

```powershell
docker compose logs -f --tail=100
docker compose logs -f startup-builder-service
```

Stop the stack without deleting persistent data:

```powershell
docker compose stop
```

Or remove the containers and network while retaining named volumes:

```powershell
docker compose down
```

Do not use `docker compose down -v` unless you intentionally want to delete the H2 and RabbitMQ volumes.

## Local development and tests

Run the Startup Builder Service tests from the repository root:

```powershell
.\mvnw.cmd -B test
```

Build the root service:

```powershell
.\mvnw.cmd -B clean package
```

Eureka and Gateway are independent Maven projects with their own POMs. The root Maven Wrapper can run them without a global Maven installation:

```powershell
.\mvnw.cmd -B -f eureka-server\pom.xml test
.\mvnw.cmd -B -f api-gateway\pom.xml test
```

For the normal integrated environment, prefer Docker Compose so the applications use the internal service DNS names (`eureka-server` and `rabbitmq`) configured by Compose.

For local development outside Docker, the Startup Builder service connects to the RabbitMQ broker on localhost:5672 and defaults to guest / guest (or the SPRING_RABBITMQ_USERNAME and SPRING_RABBITMQ_PASSWORD environment variables). In Docker Compose, the container connects to abbitmq:5672 and receives the dedicated credentials from .env. The Compose broker is published to host port 5673, so it remains separate from a locally installed RabbitMQ service on port 5672.

## Local URLs

| Purpose | URL |
|---|---|
| Eureka Dashboard | http://localhost:8761 |
| API Gateway | http://localhost:8080 |
| Gateway Swagger UI | http://localhost:8080/swagger-ui/index.html |
| Startup Builder Swagger UI | http://localhost:8085/swagger-ui/index.html |
| Startup Builder OpenAPI JSON | http://localhost:8085/v3/api-docs |
| Gateway OpenAPI proxy | http://localhost:8080/STARTUP-BUILDER/v3/api-docs |
| Startup Builder health | http://localhost:8085/actuator/health |
| Startup Builder liveness | http://localhost:8085/actuator/health/liveness |
| Startup Builder readiness | http://localhost:8085/actuator/health/readiness |
| Startup Builder metrics | http://localhost:8085/actuator/metrics |
| Gateway health | http://localhost:8080/actuator/health |
| Gateway routes | http://localhost:8080/actuator/gateway/routes |
| RabbitMQ Management UI | http://localhost:15673 |

The Gateway and service root paths do not provide a web home page; use Swagger UI, Actuator, or the API routes above. RabbitMQ UI credentials come from the local `.env` file.

## REST API overview

The controller is rooted at `/api`. Main resources include:

- Projects: `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{id}`.
- Ideas: project-scoped list/create and update/delete by idea ID.
- Plans: project-scoped read/create/update/delete.
- Goals: project-scoped list/create, update, completion, and delete.
- Tasks: goal-scoped list/create, update, completion, and delete.

See Swagger UI for request schemas, validation rules, and the complete endpoint list.

## Main project layout

```text
startup-builder-service/
├── src/main/java/com/startup/builder/   # REST, domain, persistence, messaging
├── src/main/resources/                  # Service configuration
├── src/test/java/                       # JUnit 5 and MockMvc tests
├── eureka-server/                       # Independent Eureka Server application
├── api-gateway/                          # Independent Spring Cloud Gateway application
├── .mvn/wrapper/                         # Maven Wrapper configuration
├── Dockerfile                            # Startup Builder runtime image
├── docker-compose.yml                    # Eureka, service, Gateway, RabbitMQ
├── .env.example                           # Safe local environment template
├── mvnw / mvnw.cmd                       # Maven Wrapper scripts
└── README.md
```

## Persistence and local-only files

Docker Compose stores service data in the named `startup_data` and `rabbitmq_data` volumes. Local `.env`, IDE metadata, Maven `target/` outputs, logs, temporary files, backups, and H2 database files are excluded from Git. The Maven Wrapper files and `.mvn/wrapper/` are intentionally retained in version control.
