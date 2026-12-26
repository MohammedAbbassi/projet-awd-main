# Événements Asynchrones RabbitMQ — Order & Inventory Service

## 1. Topologie AMQP (`RabbitMQConfig`)
- **Exchange principal** : `tijara360.events` (`TopicExchange`, durable)
- **Dead Letter Exchange (DLX)** : `tijara360.events.dlx` (`DirectExchange`, durable)
- **Queue consommée** : `order-inventory.product-created.queue` (routing key : `store.product.created`)
- **Dead Letter Queue (DLQ)** : `order-inventory.product-created.dlq` (routing key : `store.product.created.dlq`)
- **Retry consommateur** : 3 tentatives (`1000 ms`, multiplicateur `2.0`), puis routage vers la DLQ (`default-requeue-rejected: false`).
- **Convertisseur** : JSON (`Jackson2JsonMessageConverter`).

---

## 2. Enveloppe Commune des Événements (`DomainEvent`)
```json
{
  "eventId": "uuid",
  "type": "OrderCreated",
  "occurredAt": "2026-12-26T10:00:00Z",
  "correlationId": "uuid",
  "payload": {}
}
```

---

## 3. Événements Consommés (Entrants)

| Type | Producteur | Routing Key | Traitement & Idempotence |
| :--- | :--- | :--- | :--- |
| `ProductCreated` | `store-service` | `store.product.created` | `ProductEventConsumer` vérifie `processed_events` par `eventId` pour ignorer tout doublon, restaure `correlationId` dans le MDC et crée l'enregistrement `Inventory` initial (sans dupliquer les données du catalogue). |

Exemple de payload `ProductCreated` :
```json
{
  "eventId": "7b2a9d22-4c13-4b3a-8c34-3f65c4a1b901",
  "type": "ProductCreated",
  "occurredAt": "2026-12-26T10:00:00Z",
  "correlationId": "c1f8a210-1a1b-4c2d-9e3f-001122334455",
  "payload": {
    "productId": 42,
    "storeId": 1,
    "price": 129.00,
    "sku": "SKU-042",
    "initialQuantity": 20
  }
}
```

---

## 4. Événements Publiés (Sortants — Transactional Outbox)

Tous les événements sortants sont persistés dans `outbox_events` dans la même transaction JPA que la donnée métier, puis publiés après `AFTER_COMMIT` (ou par `OutboxRelayScheduler` toutes les 5 secondes en cas d'indisponibilité temporaire du broker, jusqu'à 5 tentatives).

| Type | Consommateurs cibles | Routing Key | Payload clé |
| :--- | :--- | :--- | :--- |
| `OrderCreated` | `analytics-service` | `order.created` | `{ orderId, storeId, total }` |
| `OrderStatusUpdated` | `analytics-service`, `notification` | `order.status.updated` | `{ orderId, storeId, previousStatus, newStatus }` |
| `OrderCancelled` | `analytics-service` | `order.cancelled` | `{ orderId, storeId, previousStatus, newStatus }` |
| `StockLow` | `ai-assistant-service` | `inventory.stock.low` | `{ productId, quantity, minimumQuantity }` |
