# Services infrastructure

The platform keeps the shared infrastructure and edge components here:

- services/discovery-server — Eureka registry (8761, internal Docker network).
- services/api-gateway — shared API Gateway (8080, the only backend entry point).

The two application microservices have dedicated Backend folders:

- Backend/startup-service — Startup Builder (8082).
- Backend/analytics-service — Analytics (8087).

Each microservice owns its own database. Startup Builder and Analytics communicate
through Eureka, the API Gateway and RabbitMQ events; neither service shares SQL
tables with the other.
