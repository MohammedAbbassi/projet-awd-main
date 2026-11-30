# Tijara360 — Analytics Service Microservices Migration & Git Integration

Implementation of the SOP document
`Standard Operating Procedures & Guidelines_ Analytics Service Microservices Migration & Git Integration.md`.

## Architecture (co-located on the host, per mail01)

| Component | Technology | Port | Role |
|---|---|---|---|
| Service Discovery | Netflix Eureka Server | **8761** | Centralized instance registry (heartbeats every 30s) |
| API Gateway | Spring Cloud API Gateway | **8085** | Single edge entry point, `lb://analytics-service` routing + aggregated Swagger UI |
| Analytics Service | Spring Boot 3.2 + MySQL | **8087** | Dashboards, reports, KPI calculations (`analytics_db`) |
| Observability | Spring Boot Actuator | `/actuator/health` | MySQL + service health relayed to Eureka |
| Message Broker | RabbitMQ | 5672 / 15672 | Consumes `OrderCreated`, `UserRegistered`, `PostPublished` |
| API Contracts | springdoc-openapi 2.5.0 | `/v3/api-docs` | Aggregated at the Gateway |

## REST contract

| Method | Endpoint | Params / Body | Success | Errors |
|---|---|---|---|---|
| GET | `/analytics/dashboard` | `?storeId=&period=` | 200 `{revenue, orders, topProducts}` | 400, 401 |
| GET | `/analytics/sales` | `?from=&to=&groupBy=` | 200 time-series array | 400, 401 |
| POST | `/reports` | `{"type","period"}` | **202** `{reportId, status}` | 400, 401 |
| GET | `/reports/{id}` | path variable | 200 detailed report | 404 |

Authentication: `Authorization: Bearer tijara360-dev-token`
(override with env var / `analytics.security.token`).

## Git workflow (SOP-105)

```bash
git checkout develop && git pull origin develop
git checkout -b Analytics-Service
git add services/analytics-service/
git commit -m "feat(analytics): add REST controllers, Eureka client registration and OpenAPI specs"
git push -u origin Analytics-Service
```

Teammates integrate with `git checkout develop && git merge Analytics-Service`.

## Local execution sequence (SOP-105 §4.3)

**Step 1 — Infrastructure datastores**

The co-located team infrastructure already provides both datastores
(`awd-mysql-order-inventory` on 3306, `awd-rabbitmq` on 5672/15672):

```bash
docker ps    # verify awd-mysql-order-inventory and awd-rabbitmq are Up
```

The `analytics_db` database is created automatically on first connection
(`createDatabaseIfNotExist=true`). If the shared containers are *not* running,
bring up standalone ones instead (must be stopped first if ports conflict):

```bash
docker compose up -d        # MySQL (3306, db analytics_db) + RabbitMQ (5672/15672)
```

**Step 2 — Eureka Discovery Server (8761)**

```bash
mvn -pl services/discovery-server spring-boot:run
# verify dashboard: http://localhost:8761
```

**Step 3 — API Gateway (8085)**

```bash
mvn -pl services/api-gateway spring-boot:run
```

**Step 4 — Analytics Service (8087)**

```bash
mvn -pl services/analytics-service spring-boot:run
```

Or run everything from the repo root: `mvn spring-boot:run` is per-module, so use
`mvn install` once and start the three modules in the order above (infra → discovery → gateway → service).

**Step 5 — Verify interconnected execution**

1. Eureka dashboard <http://localhost:8761> → `ANALYTICS-SERVICE` status **UP**.
2. Unified Swagger UI <http://localhost:8085/swagger-ui.html> → pick **Analytics Service** in the spec dropdown.
3. Execute through the Gateway:

```bash
curl -H "Authorization: Bearer tijara360-dev-token" \
  "http://localhost:8085/analytics/dashboard?storeId=1&period=MONTH"
```

## Domain model (analytics_db)

`Dashboard`, `AnalyticsReport`, `DataSource`, `AnalyticsData`, `KPI` — database-per-service,
no cross-service SQL joins (SOP-101 §1.2).

## Async events

Topic exchange `tijara360.events` with routing keys `order.created`, `user.registered`,
`post.published`; queues `analytics.order-created`, `analytics.user-registered`,
`analytics.post-published` bound to the Analytics Service.
