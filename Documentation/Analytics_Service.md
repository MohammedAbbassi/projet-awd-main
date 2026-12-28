# Analytics Service — Branch `analytics-service-new`

This branch mirrors the complete integrated team project (`main`) and includes the final
Analytics deliverables for the integration owner.

## Included in the platform

- **Backend:** `Backend/analytics-service` — Spring Boot 3 service on port **8089**
  (`analytics_db` MySQL schema), registered in Eureka (`5000`) and routed by the API Gateway
  (`8085`) on `/analytics/**`, `/reports/**`, `/dashboards/**`, `/metrics/**`.
- **REST endpoints:**
  - `GET /analytics/dashboard`, `GET /analytics/sales`
  - `POST/GET /reports`, `GET/PUT/DELETE /reports/{id}` (async report lifecycle)
  - `GET/POST /dashboards`, `GET/PUT/DELETE /dashboards/{id}`
  - `GET/POST /metrics`, `GET/PUT/DELETE /metrics/{id}`
- **Security:** stateless JWT validation at the Gateway (edge) and in the service; roles
  `ROLE_USER`, `ROLE_SELLER`, `ROLE_ADMIN`; refresh tokens rejected on protected routes.
- **Events:** consumes `UserRegistered`, `ProjectCreated`, `OrderCreated`, `PostPublished`
  from RabbitMQ (`tijara360.events` + peer exchanges); OpenFeign client to Startup Builder.
- **Frontend (Next.js):** `/app/analytics` page with dashboard KPIs, sales chart, report
  generation, and backoffice CRUD panels (`analytics-manager.tsx` for reports, dashboards,
  metrics). Role-based navigation: frontoffice (`ROLE_USER` beginner read-only, `ROLE_SELLER`
  report generation) and backoffice (`ROLE_ADMIN` full CRUD + `/app/admin`).
- **Swagger:** aggregated at `http://localhost:8085/swagger-ui.html` (entry
  "7. Analytics Service" → `/v3/api-docs/analytics`), linked from the app menu, settings and
  backoffice page.
- **Docker:** `Backend/docker-compose.yml` runs the full stack (`mysql-db`, `analytics-db`,
  `redis`, `rabbitmq`, `discovery-server`, all 8 services, `api-gateway`, `frontend`).

## Run

```powershell
docker compose -f Backend/docker-compose.yml up --build
```

- Frontend: `http://localhost:3000` (demo/seed accounts: `admin@esprit.tn` / `admin123`,
  `seller@esprit.tn` / `password123`, `beginner@esprit.tn` / `password123`)
- Gateway: `http://localhost:8085` — Swagger: `http://localhost:8085/swagger-ui.html`
- Eureka: `http://localhost:5000`

## Verify

```powershell
.\mvnw.cmd -f Backend/pom.xml -pl analytics-service,api-gateway,identity-service test
cd Frontend; npm run build
docker compose -f Backend/docker-compose.yml config --quiet
```

Analytics tests: 17 API integration + 1 context = 18 tests passing.
