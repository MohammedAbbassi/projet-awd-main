# Startup Builder Microservice (Standalone — 4SSA10 AWD)

Standalone microservice stack aligned with the `4SSA10` Architecture Web Distribuée course (Ch. 2–9) and whiteboard architecture.

## Architecture & Ports

| Service | Port | Description |
| :--- | :--- | :--- |
| **Frontend (`startup-builder-ui`)** | `http://localhost:3001` | Next.js UI with Keycloak OIDC Login / Register / Logout (PKCE). Calls **only** the API Gateway. |
| **API Gateway (`api-gateway`)** | `http://localhost:5000` | Single entry point. Keycloak RS256 JWT validation, `lb://STARTUP-BUILDER-SERVICE` routing, Random LoadBalancer, Resilience4j Circuit Breaker, Swagger UI (`/swagger-ui.html`), Actuator. |
| **Eureka (`eureka-server`)** | `http://localhost:8761` | Service Discovery dashboard + Actuator. |
| **Keycloak (`keycloak`)** | `http://localhost:8180` | Realm `startup-builder` (roles `USER`, `SELLER`, `ADMIN`, self-registration enabled, public PKCE client `startup-builder-web`). |
| **Startup Service (`startup-builder-service`)** | internal `8081` | Full CRUD on Projects, Ideas, Business Plans, Goals, Tasks. Keycloak OAuth2 Resource Server (`USER`/`SELLER`/`ADMIN`). MySQL DB + RabbitMQ domain events + RFC 7807/9457 errors + Swagger + Actuator. |
| **MySQL (`startup-db`)** | internal `3306` | Dedicated `startup_builder_db` (`startup_app` user). |
| **RabbitMQ (`rabbitmq`)** | UI `http://localhost:15673` | Topic exchange `startup.domain.events`, queue `startup.project.events`. |

## Quick Start (Docker Compose)

```powershell
# .env is already generated locally; otherwise copy .env.example -> .env
docker compose up -d --build
```

Open:
- Frontend: http://localhost:3001 (click **Se connecter avec Keycloak** or **Créer un compte**)
- API Gateway Swagger UI: http://localhost:5000/swagger-ui.html
- Eureka Dashboard: http://localhost:8761
- RabbitMQ UI: http://localhost:15673
- Keycloak Admin: http://localhost:8180

## Full CRUD Endpoints (via API Gateway `http://localhost:5000`)

- **Projects**: `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{id}`
- **Ideas**: `GET/POST /api/projects/{id}/ideas`, `GET/PUT/DELETE /api/ideas/{id}`
- **Business Plan**: `GET/POST/PUT/DELETE /api/projects/{id}/plan`
- **Goals**: `GET/POST /api/projects/{id}/goals`, `GET/PUT/DELETE /api/goals/{id}`, `PATCH /api/goals/{id}/complete`
- **Tasks**: `GET/POST /api/goals/{id}/tasks`, `GET/PUT/DELETE /api/tasks/{id}`, `PATCH /api/tasks/{id}/complete`

All `/api/**` and `/STARTUP-BUILDER/**` routes require a valid Keycloak Bearer token with role `USER`, `SELLER`, or `ADMIN`.
