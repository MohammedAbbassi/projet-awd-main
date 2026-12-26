# Architecture — Order & Inventory Service (`order-inventory-service`)

## 1. Principes Architecturaux
- **Database per Service** : base isolée `orderinventorydb` (H2 en dev, MySQL 8 en production/Docker). Aucune lecture/écriture directe dans les bases d'`identity-service` ou `store-service`.
- **Identifiants externes** : `storeId`, `customerId` et `productId` sont stockés comme références externes (pas de clés étrangères cross-service).
- **Cohérence & Concurrence** :
  - `@Transactional` sur les opérations critiques (`OrderService`, `InventoryService`, `DeliveryService`).
  - Verrouillage optimiste `@Version` sur `Inventory`, `Order` et `Delivery` → conflits mappés en `409 Conflict`.
  - Distinction `quantityAvailable` (disponible à la vente) et `quantityReserved` (réservé par les commandes `PENDING` / `CONFIRMED` / `PROCESSING`), avec `totalQuantity = quantityAvailable + quantityReserved`.
- **Fiabilité Événementielle (Transactional Outbox)** :
  - Les événements métier sont enregistrés dans `outbox_events` dans la même transaction JPA que les entités métier, puis publiés sur RabbitMQ après commit (`AFTER_COMMIT`) avec relais planifié (`OutboxRelayScheduler`).
  - Les consommateurs garantissent l'idempotence via `processed_events`.
- **Observabilité** : filtre `CorrelationIdFilter` propageant `X-Correlation-Id` dans le MDC SLF4J, les réponses HTTP, les appels OpenFeign et les événements RabbitMQ.

---

## 2. Diagramme d'Architecture Globale

```mermaid
flowchart LR
    FE["Frontend (SPA / Mobile)"]
    GW["API Gateway (:8085)\nCORS · Circuit Breaker · CorrelationId"]
    EU["Discovery Server Eureka (:8761)"]
    ID["Identity Service (:8082)\nJWT · Users · Roles"]
    ST["Store Service\nCatalogue Produits"]
    OI["Order & Inventory Service (:8084)\nOrders · Stock · Movements · Deliveries"]
    DB[("MySQL 8\norderinventorydb")]
    RMQ[("RabbitMQ\ntijara360.events + DLX")]

    FE -->|HTTPS / REST JSON| GW
    GW -->|REST /api/v1/auth/**| ID
    GW -->|REST /api/v1/stores/**, /products/**| ST
    GW -->|REST /api/v1/orders/**, /inventory/**, /deliveries/**| OI

    GW -.->|Discovery| EU
    ID -.->|Register| EU
    ST -.->|Register| EU
    OI -.->|Register| EU

    OI -->|OpenFeign REST + Resilience4j| ST
    OI -->|JPA / JDBC| DB
    ST -->|Async: ProductCreated| RMQ
    RMQ -->|Consume + Idempotence + DLQ| OI
    OI -->|Async Outbox: OrderCreated, OrderStatusUpdated, OrderCancelled, StockLow| RMQ
```

---

## 3. Diagramme de Séquence — Création de Commande, Réservation Stock & `OrderCreated`

```mermaid
sequenceDiagram
    autonumber
    actor Client as Frontend / Vendeur
    participant GW as API Gateway (8085)
    participant OI as Order & Inventory Service (8084)
    participant Auth as JwtFilter & StoreAuthorization
    participant Store as Store Service (OpenFeign)
    participant DB as MySQL / H2 (orderinventorydb)
    participant Outbox as Outbox & RabbitMQ

    Client->>GW: POST /api/v1/orders (Bearer JWT, X-Correlation-Id)
    GW->>OI: Route lb://order-inventory-service
    OI->>Auth: Valide JWT + verifie acces storeId
    alt JWT invalide ou storeId interdit
        Auth-->>Client: 401 Unauthorized / 403 Forbidden
    end

    opt Validation synchrone store-service activee
        OI->>Store: GET /api/v1/products/{productId} (X-Correlation-Id)
        Store-->>OI: Product DTO (storeId, price)
    end

    OI->>DB: BEGIN TRANSACTION
    loop Pour chaque OrderItem
        OI->>DB: SELECT Inventory (avec @Version)
        alt Stock insuffisant
            OI-->>Client: 409 Conflict (ROLLBACK)
        else Stock disponible >= quantite
            OI->>DB: quantityAvailable -= qty, quantityReserved += qty
            OI->>DB: INSERT StockMovement (RESERVATION)
            opt quantityAvailable <= minimumQuantity
                OI->>DB: INSERT OutboxEvent (StockLow)
            end
        end
    end

    OI->>DB: INSERT Order (totalAmount BigDecimal) + OrderItems (+ Delivery optionnelle)
    OI->>DB: INSERT OutboxEvent (OrderCreated)
    OI->>DB: COMMIT TRANSACTION

    Note over OI,Outbox: Apres COMMIT (AFTER_COMMIT)
    OI->>Outbox: Publish OrderCreated (+ StockLow) sur tijara360.events
    OI-->>Client: 201 Created (OrderResponse + trackingNumber)
```

---

## 4. Entités & Relations UML (`orderinventorydb`)
1. **`Order` (`ORDERS`)** `1` ── `1..*` **`OrderItem` (`ORDER_ITEMS`)** (composition, cascade + `orphanRemoval`)
2. **`Order` (`ORDERS`)** `1` ── `0..1` **`Delivery` (`DELIVERIES`)** (contrainte unique sur `order_id`)
3. **`OrderItem` (`ORDER_ITEMS`)** `0..*` ── `1` **`Inventory` (`STOCK_ITEMS`)** (vérification disponibilité + snapshot `productId`/`productName`)
4. **`Inventory` (`STOCK_ITEMS`)** `1` ── `0..*` **`StockMovement` (`STOCK_MOVEMENTS`)** (piste d'audit immuable)
5. **`OutboxEvent` (`OUTBOX_EVENTS`)** & **`ProcessedEvent` (`PROCESSED_EVENTS`)** (fiabilité transactionnelle & idempotence RabbitMQ)
