# Analytics Service

Stateless analytics bounded context for Tijara360: dashboards, sales time series,
asynchronous report generation, KPI ingestion from RabbitMQ events and a
synchronous OpenFeign call to the Startup Builder Service.

| Component | Value |
|---|---|
| Port | **8087** (via API Gateway **8080**) |
| Eureka | `http://localhost:8761/eureka/` |
| Database | `analytics_db` on the dedicated `analytics-db` MySQL service (container port `3306`, internal Docker network only) |
| Security | Spring OAuth2 Resource Server; validates Keycloak issuer/JWK and maps realm/client roles to `ROLE_*` |
| Feign peer | `startup-service` (`GET /api/projects`) |

## REST contract (through the API Gateway)

| Method | Endpoint | Params / Body | Success |
|---|---|---|---|
| GET | `/analytics/dashboard` | `?storeId=&period=` | `200 {storeId, period, revenue, orders, topProducts[]}` |
| GET | `/analytics/sales` | `?from=&to=&groupBy=` | `200 [{period, orders, revenue}]` |
| POST | `/reports` | `{"type","period","exportFormat?","title?"}` | `202 {reportId, status:"PROCESSING"}` |
| GET | `/reports` | `?status=&type=` | `200 [{reportId, title, type, status, period, generatedAt, exportFormat}]` |
| GET | `/reports/{id}` | path variable | `200 {reportId, title, type, status, period, generatedAt, exportFormat, kpis[]}` |
| PUT | `/reports/{id}` | `{"title?","type?","period?","exportFormat?","status?"}` | `200 ReportDetailResponse` |
| DELETE | `/reports/{id}` | path variable | `204` |
| GET | `/dashboards` | â€” | `200 [{id, name, storeId, createdAt, reportCount}]` |
| GET | `/dashboards/{id}` | path variable | `200 DashboardEntityResponse` |
| POST | `/dashboards` | `{"name","storeId?"}` | `201 DashboardEntityResponse` |
| PUT | `/dashboards/{id}` | `{"name","storeId?"}` | `200 DashboardEntityResponse` |
| DELETE | `/dashboards/{id}` | path variable | `204` |
| GET | `/metrics` | `?storeId=&reportId=` | `200 [{id, name, value, unit, calculatedAt, storeId, reportId}]` |
| GET | `/metrics/{id}` | path variable | `200 MetricResponse` |
| POST | `/metrics` | `{"name","value","unit","storeId?","reportId?"}` | `201 MetricResponse` |
| PUT | `/metrics/{id}` | `{"name","value","unit","storeId?","reportId?"}` | `200 MetricResponse` |
| DELETE | `/metrics/{id}` | path variable | `204` |

`period` (`TODAY|WEEK|MONTH|QUARTER|YEAR` for dashboard, `DAILY|WEEKLY|MONTHLY|QUARTERLY|YEARLY` for reports),
`groupBy` (`DAY|WEEK|MONTH`), `type` (`SUMMARY|SALES|KPI|INVENTORY|AUDIENCE`),
`status` (`PROCESSING|COMPLETED|FAILED`). Unknown ids return RFC 9457 `404`.

All business endpoints require `ROLE_USER`, `ROLE_SELLER` or `ROLE_ADMIN` in a
signed `Authorization: Bearer <jwt>` access token issued by the Keycloak realm
configured by `KEYCLOAK_ISSUER_URI`. The service validates the issuer and fetches
signing keys from `KEYCLOAK_JWK_SET_URI`; `userId`/ `uid` / `sub` are resolved
as the authenticated user name and Keycloak realm/client roles become `ROLE_*`
authorities. Errors use RFC 9457 Problem Details.

## RabbitMQ events (`RABBITMQ_ENABLED=true`)

Queues are bound to the `tijara360.events` exchange, plus the peer exchanges
`tijara.events` (Marketing) and `startup.domain.events` (Startup Builder):

| Event | Queue | Routing-key pattern | Producer on main |
|---|---|---|---|
| `OrderCreated` | `analytics.order.created.queue` | `#.order.created` | `order-inventory-service` (`tijara360.events` / `order.created`) |
| `PostPublished` | `analytics.post.published.queue` | `#.post.published` | `marketing-service` (`tijara.events` / `marketing.post.published`) |
| `ProjectCreated` | `analytics.project.created.queue` | `#.project.created` | `startup-service` (`startup.domain.events` / `startup.project.created`) |
| `UserRegistered` | `analytics.user.registered.queue` | `#.user.registered` | `identity-service` (`tijara360.events` / `user.registered`) |

Listeners accept the common envelope `{eventId, type, occurredAt, payload}` as
well as flat payloads and snake_case/camelCase fields.

## Run & test

```bash
# From repository root
mvn -B -f Backend/analytics-service/pom.xml test
mvn -B -f Backend/analytics-service/pom.xml spring-boot:run

# Docker (Backend stack includes analytics-db, discovery-server, analytics-service, api-gateway)
docker compose up -d --build
```
