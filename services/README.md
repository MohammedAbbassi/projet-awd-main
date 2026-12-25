# Tijara360 - Analytics Service (SOP/SOG execution)

Implementation of the Analytics Service specification for the Tijara360
e-commerce SaaS platform. All service code lives in `services/analytics-service`
(the existing parent reactor layout on this repository; the branch also keeps
`Backend/` untouched for teammate modules).

## Architecture

| Component | Technology | Port | Role |
|---|---|---|---|
| Service Registry | Netflix Eureka Server | **8761** | Centralised registry, 30 s heartbeats |
| API Gateway | Spring Cloud Gateway | **8080** | Single edge entry point, edge JWT validation, `lb://` routing, aggregated Swagger UI |
| Analytics Service | Spring Boot 3.2 + MySQL | **8087** | Dashboards, reports, KPI calculations (`analytics_db`) |
| Analytics DB | stock `mysql:8.0` image | **3307 → 3306** | Dedicated `analytics_db` schema |
| Startup DB | stock `mysql:8.0` image | **3308 → 3306** | Dedicated `startup_db` schema (teammate service) |
| Message Broker | RabbitMQ | **5672** / **15672** | Asynchronous event ingestion |
| Observability | Actuator | `/actuator/health` | MySQL + service health relayed to Eureka |
| API Contracts | springdoc-openapi 2.5.0 | `/v3/api-docs` | Aggregated at the Gateway |

### Security (SOP-105)

* The **API Gateway** validates the `Authorization: Bearer <jwt>` signature
  (HMAC, shared secret `JWT_SECRET`, default is the identity-service dev secret),
  extracts `userId` and `roles`, and forwards `X-User-Id`, `X-User-Roles` and
  `Authorization` downstream.
* The **Analytics Service** uses a stateless Spring Security filter
  (`JwtAuthenticationFilter`) that validates the JWT locally or reads the
  gateway-propagated headers and populates `SecurityContextHolder`.
  `/analytics/**` and `/reports/**` require `ROLE_USER` or `ROLE_ADMIN`.
* Missing/invalid tokens return **401** and `/actuator/**`, `/v3/api-docs/**`,
  `/swagger-ui/**` stay open for probes and the aggregated Swagger UI.
* All errors use **RFC 9457 Problem Details** (`application/problem+json`):
  `type`, `title`, `status`, `detail`, `instance`, `timestamp`.

## REST contract (SOP-101)

| Method | Endpoint | Params / Body | Success | Errors |
|---|---|---|---|---|
| GET | `/analytics/dashboard` | `?storeId=&period=` | 200 `{revenue, orders, topProducts[]}` | 400, 401 |
| GET | `/analytics/sales` | `?from=&to=&groupBy=` | 200 `[{timestamp, value}]` | 400, 401 |
| POST | `/reports` | `{"type","period"}` | **202** `{reportId, status:"PROCESSING"}` | 400, 401 |
| GET | `/reports/{id}` | path variable | 200 `{id, title, reportType, status, period, generatedAt, kpis[]}` | 401, 404 |

`period`: `TODAY|WEEK|MONTH|QUARTER|YEAR` for dashboard,
`DAILY|WEEKLY|MONTHLY|QUARTERLY|YEARLY` for reports.
`groupBy`: `DAY|WEEK|MONTH`. `type`: `SUMMARY|SALES|KPI|INVENTORY|AUDIENCE`.

## Domain model (`analytics_db`, SOP-102)

Package `com.tijara360.analytics.entity`:

* `Dashboard` 1—* `AnalyticsReport` (`reports`)
* `AnalyticsReport` 1—* `KPI` (`kpis`, stored with `report_id`)
* `DataSource` 1—* `AnalyticsData` (`data_source_id`)
* Scalar cross-service references only: `AnalyticsData.projectId`,
  `DataSource.projectId` (no JPA relationship or FK to `startup_db`).

## Asynchronous events (SOP-104)

| Event | Queue | Listener |
|---|---|---|
| `UserRegistered` | `analytics.user.registered.queue` | `BusinessEventListeners` |
| `ProjectCreated` | `analytics.project.created.queue` | `ProjectCreatedListener` |
| `OrderCreated` | `analytics.order.created.queue` | `BusinessEventListeners` |
| `PostPublished` | `analytics.post.published.queue` | `BusinessEventListeners` |

Queues are bound to the platform topic exchange `tijara360.events` and to
peer exchanges already used by teammates (`tijara.events`,
`startup.domain.events`) with `#.<event>` routing-key patterns. Listeners
accept the common envelope `{eventId, type, occurredAt, payload}` as well as
flat payloads, camelCase/snake_case fields and ISO-8601/epoch timestamps.

## Synchronous inter-service calls (SOP-104)

`StartupClient` (`com.tijara360.analytics.client`) is a declarative OpenFeign
client targeting the logical Eureka service `startup-service` (`/api/projects`).
Report generation queries live project counts through it and falls back to the
locally ingested `PROJECT_CREATED` events when the peer is unavailable.

## Containers (SOP-107)

Custom multi-stage Dockerfiles exist for every application component:

* `services/analytics-service/Dockerfile` (port 8087)
* `services/api-gateway/Dockerfile` (port 8080)
* `services/discovery-server/Dockerfile` (port 8761)

Database containers use the official stock `mysql:8.0` image — there is no
custom database image descriptor. Orchestration manifest at repository root:

```bash
docker compose up -d --build                         # analytics stack
docker compose --profile startup up -d --build       # + teammate startup-service (8082)
```

Services: `rabbitmq`, `analytics-db` (3307), `startup-db` (3308),
`eureka-server` (8761), `analytics-service` (8087), `api-gateway` (8080),
and `startup-service` (8082, `startup` profile; built from teammate module via
`STARTUP_SERVICE_CONTEXT`, default `./Backend/startup-service`).

## Local execution

```bash
# 1. Infrastructure + registry + gateway + service
docker compose up -d --build

# 2. Or run applications from the host (infra via compose)
mvn -pl services/discovery-server spring-boot:run
mvn -pl services/api-gateway spring-boot:run
mvn -pl services/analytics-service spring-boot:run
```

Verify:

1. Eureka dashboard <http://localhost:8761> → `ANALYTICS-SERVICE` **UP**.
2. Aggregated Swagger UI <http://localhost:8080/swagger-ui.html> → choose
   **Analytics Service**.
3. Call through the Gateway with a JWT signed with the shared secret:

```bash
curl -H "Authorization: Bearer <jwt>" \
  "http://localhost:8080/analytics/dashboard?storeId=1&period=MONTH"
```

## Tests

```bash
mvn -pl services/analytics-service -am test
```

13 integration/context tests cover JWT/gateway-header security, RFC 9457
errors, dashboard/sales aggregation, async report lifecycle with KPIs,
OpenFeign-backed project metrics and RabbitMQ listener parsing.
