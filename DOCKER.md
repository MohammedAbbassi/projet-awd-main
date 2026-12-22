# Docker deployment

This document describes the Docker Compose deployment defined by the root `docker-compose.yml`.

## Services

| Compose service | Container port | Local port | Purpose |
|---|---:|---:|---|
| `eureka-server` | 8761 | 8761 | Service discovery |
| `startup-builder-service` | 8085 | 8085 | Startup project REST API |
| `api-gateway` | 8080 | 8080 | API entry point and routing |
| `rabbitmq` | 5672 / 15672 | 5673 / 15673 | AMQP broker / management UI |

All published ports are bound to `127.0.0.1`. H2 data is stored in the named Docker volume `startup_data`; RabbitMQ data is stored in `rabbitmq_data`.

## Prepare and start

Use JDK 21 for local Maven builds. For the containerized stack, Docker Desktop and a running Docker Engine are required.

Create the local secrets file from the template and choose a private RabbitMQ password:

```powershell
Copy-Item .env.example .env
```

Do not commit `.env`. Keep the example template in version control.

Validate and start:

```powershell
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

Follow logs:

```powershell
docker compose logs -f --tail=100
docker compose logs -f startup-builder-service
```

## Architecture and RabbitMQ event flow

- API Gateway routes `/api/**` and `/STARTUP-BUILDER/**` to `STARTUP-BUILDER-SERVICE` through Eureka/LoadBalancer.
- The Startup Builder Service publishes project events after the database transaction commits.
- Exchange: `startup.domain.events` (durable topic exchange).
- Routing keys: `startup.project.<action>`.
- Queue: `startup.project.events` (durable), bound with `startup.project.#`.
- `StartupProjectEventConsumer` consumes from that queue and logs the event summary.

The `Backend/*` directories are placeholders only; they are not separate deployed applications in this Compose configuration.

## Local verification URLs

- Eureka: http://localhost:8761
- Gateway Swagger UI: http://localhost:8080/swagger-ui/index.html
- Startup Builder Swagger UI: http://localhost:8085/swagger-ui/index.html
- Gateway health: http://localhost:8080/actuator/health
- Startup Builder health: http://localhost:8085/actuator/health
- RabbitMQ Management: http://localhost:15673

RabbitMQ Management uses the username and password configured in the local `.env` file.

## Stop safely

Stop without deleting data:

```powershell
docker compose stop
```

Remove containers and the Compose network while retaining named volumes:

```powershell
docker compose down
```

Avoid `docker compose down -v` unless you intentionally want to remove persistent application and RabbitMQ data.
