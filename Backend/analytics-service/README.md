# Analytics Service

Stateless analytics bounded context for Tijara360: dashboards, sales time series,
asynchronous report generation, KPI ingestion from RabbitMQ events and a
synchronous OpenFeign call to the Startup Builder Service.

| Component | Value |
|---|---|
| Port | **8089** (via API Gateway **8085**) |
| Eureka | `http://localhost:5000/eureka/` |
| Database | `awd_project_db` on MySQL `3306` by default (XAMPP/local), or H2 with `--spring.profiles.active=h2` |
| Security | Spring Security stateless JWT filter (shared `jwt.secret` with `identity-service`) |
| Feign peer | `startup-builder-service` (`GET /api/projects`) |

## REST contract (through the API Gateway)

| Method | Endpoint | Params / Body | Success |
|---|---|---|---|
| GET | `/analytics/dashboard` | `?storeId=&period=` | `200 {storeId, period, revenue, orders, topProducts[]}` |
| GET | `/analytics/sales` | `?from=&to=&groupBy=` | `200 [{period, orders, revenue}]` |
| POST | `/reports` | `{"type","period"}` | `202 {reportId, status:"PROCESSING"}` |
| GET | `/reports/{id}` | path variable | `200 {reportId, title, type, status, period, generatedAt, exportFormat, kpis[]}` |

`period` (`TODAY|WEEK|MONTH|QUARTER|YEAR` for dashboard, `DAILY|WEEKLY|MONTHLY|QUARTERLY|YEARLY` for reports),
`groupBy` (`DAY|WEEK|MONTH`), `type` (`SUMMARY|SALES|KPI|INVENTORY|AUDIENCE`).

All business endpoints require `ROLE_USER`, `ROLE_SELLER` or `ROLE_ADMIN` in a
signed `Authorization: Bearer <jwt>` header issued by `identity-service`; errors
use RFC 9457 Problem Details.

## RabbitMQ events (`RABBITMQ_ENABLED=true`)

Queues are bound to the `tijara360.events` exchange, plus the peer exchanges
`tijara.events` (Marketing) and `startup.domain.events` (Startup Builder):

| Event | Queue | Routing-key pattern | Producer on main |
|---|---|---|---|
| `OrderCreated` | `analytics.order.created.queue` | `#.order.created` | `order-inventory-service` (`tijara360.events` / `order.created`) |
| `PostPublished` | `analytics.post.published.queue` | `#.post.published` | `marketing-service` (`tijara.events` / `marketing.post.published`) |
| `ProjectCreated` | `analytics.project.created.queue` | `#.project.created` | `startup-service` (once it publishes `startup.domain.events`) |
| `UserRegistered` | `analytics.user.registered.queue` | `#.user.registered` | `identity-service` (once it publishes the event) |

Listeners accept the common envelope `{eventId, type, occurredAt, payload}` as
well as flat payloads and snake_case/camelCase fields.

## Run & test

```bash
# From repository root
./mvnw -f Backend/analytics-service/pom.xml test
./mvnw -f Backend/analytics-service/pom.xml spring-boot:run

# Docker (Backend stack includes analytics-db, discovery-server, analytics-service, api-gateway)
docker compose -f Backend/docker-compose.yml up -d --build
```
