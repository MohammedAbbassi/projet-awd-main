# Order & Inventory Service — Tijara360 / MarketLab

Microservice responsable de la gestion des **commandes**, **lignes de commande**, **stocks**, **mouvements de stock**, **alertes de stock bas** et **livraisons**.

## Stack Technique
- **Java 17** & **Spring Boot 3.3.4**
- **Spring Data JPA** (H2 en mémoire par défaut, profil `mysql` disponible pour MySQL 8)
- **Spring Security + JJWT** (validation des tokens JWT émis par `identity-service`)
- **Spring AMQP / RabbitMQ** (consommation de `ProductCreated`, publication de `OrderCreated`, `OrderStatusUpdated`, `OrderCancelled`, `StockLow`)
- **Spring Cloud Netflix Eureka Client** (port `8084`, enregistré sur `http://localhost:8761/eureka/`)
- **OpenAPI 3 / Swagger UI** (`/swagger-ui.html`, agrégé sur l'API Gateway `http://localhost:8085/swagger-ui.html`)

## Structure du Projet
```
order-inventory-service/
├── src/main/java/com/esprit/awd/orderinventory/
│   ├── config/         # OpenAPI & RabbitMQ
│   ├── controller/     # OrderController, InventoryController, DeliveryController
│   ├── dto/            # Objets d'échange & pagination
│   ├── event/          # Enveloppe DomainEvent, Publisher & Consumer RabbitMQ
│   ├── exception/      # Exceptions métier & GlobalExceptionHandler
│   ├── model/          # Order, OrderItem, Delivery, Inventory, StockMovement
│   ├── repository/     # Spring Data JPA Repositories
│   ├── security/       # Filtre JWT & SecurityConfig
│   └── service/        # OrderService, InventoryService, DeliveryService, Mapper
└── src/test/java/      # Tests unitaires et d'intégration MockMvc
```

## Endpoints Principaux (`/api/v1` via API Gateway `8085` ou direct `8084`)
- `POST /api/v1/orders` — Créer une commande (décrémente le stock, génère le total, publie `OrderCreated` / `StockLow`)
- `GET /api/v1/orders?storeId=&status=&page=&size=` — Lister les commandes paginées
- `GET /api/v1/orders/{id}` — Consulter une commande
- `GET /api/v1/orders/{orderId}/items` & `POST /api/v1/orders/{orderId}/items` — Lister / ajouter des articles d'une commande
- `PATCH /api/v1/orders/{orderId}/items/{itemId}` & `DELETE /api/v1/orders/{orderId}/items/{itemId}` — Modifier / retirer un article avec ajustement automatique du stock
- `PATCH /api/v1/orders/{id}/status` — Mettre à jour le statut (validation de machine à états, restitution du stock si `CANCELLED`)
- `POST /api/v1/orders/{id}/cancel` — Annuler une commande et libérer le stock
- `POST /api/v1/inventory` — Initialiser le stock d'un produit
- `GET /api/v1/inventory` & `GET /api/v1/inventory/low-stock` — Consulter les stocks et alertes
- `GET /api/v1/inventory/{productId}/availability?quantity=` — Vérifier la disponibilité d'un produit
- `POST /api/v1/inventory/{productId}/movements` & `GET /api/v1/inventory/{productId}/movements` & `GET /api/v1/movements` — Enregistrer et consulter les mouvements de stock
- `PUT /api/v1/stock/{productId}` & `POST /api/v1/stock/{productId}/adjust` — Mettre à jour / ajuster le stock
- `POST /api/v1/orders/{orderId}/delivery`, `GET /api/v1/deliveries/{id}`, `GET /api/v1/deliveries/track/{trackingNumber}`, `PATCH /api/v1/deliveries/{id}/status` — Gérer et suivre les livraisons

## Démarrage Rapide
1. Démarrer `discovery-server` (`8761`), `identity-service` (`8082`) et `api-gateway` (`8085`).
2. Démarrer `order-inventory-service` (`8084`) avec le profil par défaut (H2 en mémoire) ou `--spring.profiles.active=mysql` avec Docker Compose.
