# Déploiement Docker & Docker Compose — Tijara360 / MarketLab

## 1. Architecture Conteneurisée (`Backend/docker-compose.yml`)
Le fichier global [docker-compose.yml](../docker-compose.yml) orchestre sur le réseau dédié `tijara360-network` :
- `mysql-order-inventory` (MySQL 8.4 sur le port `3306`, volume persistant `mysqldata_order_inventory`, healthcheck `mysqladmin ping`)
- `rabbitmq` (RabbitMQ 3 Management sur `5672` et console `15672`, volume persistant `rabbitmq_data`, healthcheck `rabbitmq-diagnostics`)
- `postgres-identity` (PostgreSQL 16 pour `identity-service` sur `5432`)
- `redis` (Redis 7 sur `6379`)
- `discovery-server` (Eureka sur `8761`)
- `order-inventory-service` (port `8084`, profil Spring `mysql`, utilisateur non-root `appuser`)
- `api-gateway` (port `8085`)

---

## 2. Configuration des Variables d'Environnement
Copiez le modèle [`.env.example`](../.env.example) vers `.env` dans `Backend/` avant le lancement :

```powershell
cd Backend
Copy-Item .env.example .env
```

Modifiez ensuite les mots de passe et `JWT_SECRET` (minimum 32 caractères / 256 bits) dans `Backend/.env`.

---

## 3. Commandes Docker

### Lancer toute la stack (`MySQL + RabbitMQ + Eureka + Order & Inventory + API Gateway`)
```powershell
cd Backend
docker compose up --build -d
```

### Lancer uniquement l'infrastructure (MySQL + RabbitMQ) pour un démarrage IDE en profil `mysql`
```powershell
cd Backend
docker compose up -d mysql-order-inventory rabbitmq
```
Puis démarrez `order-inventory-service` avec :
```powershell
$env:SPRING_PROFILES_ACTIVE="mysql"
$env:MYSQL_HOST="localhost"
$env:MYSQL_PASSWORD="change_me_mysql_password"
mvn -f Backend\order-inventory-service\pom.xml spring-boot:run
```

### Vérifier l'état des conteneurs et des logs
```powershell
docker compose ps
docker compose logs -f order-inventory-service
```

### Arrêter la stack (en conservant les volumes MySQL/RabbitMQ)
```powershell
docker compose down
```
