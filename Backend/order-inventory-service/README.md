# Order & Inventory Service — Tijara360 / MarketLab

Microservice Spring Boot responsable de la gestion des **commandes**, **lignes de commande**, **stocks (disponibles et réservés)**, **mouvements de stock**, **alertes de stock faible** et **livraisons** dans l'architecture distribuée **Tijara360 / MarketLab (AWD — ESPRIT)**.

---

## Stack Technique
- **Java 17** & **Spring Boot 3.3.4**
- **Spring Cloud 2023.0.3** (Eureka Client, OpenFeign, Resilience4j Circuit Breaker)
- **Spring Data JPA** (H2 en mémoire par défaut ; profil `mysql` pour MySQL 8)
- **Spring Security + JJWT 0.12.6** (validation des tokens JWT émis par `identity-service` + contrôle de propriété `storeIds`/`userId`)
- **Spring AMQP / RabbitMQ** (Transactional Outbox, Retry + Dead Letter Queue, idempotence consommateur)
- **OpenAPI 3 / Swagger UI** (`/swagger-ui.html`)
- **Spring Boot Actuator** (`/actuator/health`, `/actuator/info`, `/actuator/metrics`)

---

## Documentation Associée
- [ARCHITECTURE.md](ARCHITECTURE.md) — Architecture globale, modèle de données, concurrence et diagrammes Mermaid
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md) — Contrats REST `/api/v1`, exemples JSON et codes HTTP
- [RABBITMQ_EVENTS.md](RABBITMQ_EVENTS.md) — Événements consommés/publiés, Outbox, Retry et DLQ
- [DOCKER_SETUP.md](DOCKER_SETUP.md) — Build Dockerfile, profils Spring et Docker Compose

---

## Démarrage Rapide

### 1. Développement local (H2 en mémoire)
Par défaut, la sécurité JWT est activée (`JWT_SECURITY_ENABLED=true`). Pour ouvrir Swagger sans token en démo locale autonome, passez `JWT_SECURITY_ENABLED=false` et `EUREKA_ENABLED=false` :
```powershell
mvn -f Backend\order-inventory-service\pom.xml spring-boot:run
```
Variables utiles en local :
- `JWT_SECURITY_ENABLED` (`true` par défaut)
- `EUREKA_ENABLED` (`true` par défaut, `EUREKA_URL=http://localhost:8761/eureka/`)
- `RABBITMQ_ENABLED` (`false` en H2 local, `true` avec profil `mysql`)

### 2. Tests automatisés
```powershell
mvn -f Backend\order-inventory-service\pom.xml clean test
mvn -f Backend\order-inventory-service\pom.xml clean package
```
