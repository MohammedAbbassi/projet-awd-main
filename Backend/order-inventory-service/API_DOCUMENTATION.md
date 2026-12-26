# Documentation API REST — Order & Inventory Service (`/api/v1`)

Base URL directe : `http://localhost:8084`  
Base URL via API Gateway : `http://localhost:8085`  
Swagger UI : `http://localhost:8084/swagger-ui.html` (ou `http://localhost:8085/swagger-ui.html`)

## Authentification & En-têtes
- `Authorization: Bearer <JWT>` (requis lorsque `JWT_SECURITY_ENABLED=true`, signé HMAC-SHA256 par `identity-service`).
- `X-Correlation-Id: <uuid>` (optionnel en entrée ; généré et propagé automatiquement dans la réponse, les logs et les événements RabbitMQ).
- **Propriété des ressources** : si le JWT contient les claims `storeIds` et/ou `userId`, l'accès est restreint aux boutiques autorisées (`403 Forbidden` sinon). `ROLE_ADMIN` a accès global.

---

## 1. Commandes (`OrderController`)

| Méthode | Endpoint | Description | Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/orders` | Crée une commande, réserve le stock et calcule le total | `201`, `400`, `401`, `403`, `404`, `409` |
| `GET` | `/api/v1/orders?storeId=&status=&customerId=&page=0&size=20` | Liste paginée avec filtres | `200`, `401`, `403` |
| `GET` | `/api/v1/orders/{id}` | Détail d'une commande (+ articles + livraison) | `200`, `403`, `404` |
| `PATCH` | `/api/v1/orders/{id}` | Met à jour les coordonnées client ou notes (`PENDING`/`CONFIRMED`) | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/orders/{id}/status` | Met à jour le statut avec validation de transition | `200`, `400`, `404`, `409` |
| `POST` | `/api/v1/orders/{id}/cancel` | Annule la commande et libère le stock réservé/sorti | `200`, `404`, `409` |
| `GET` | `/api/v1/orders/{orderId}/items` | Liste les lignes d'une commande | `200`, `404` |
| `POST` | `/api/v1/orders/{orderId}/items` | Ajoute un article et réserve le stock | `201`, `404`, `409` |
| `PATCH` | `/api/v1/orders/{orderId}/items/{itemId}` | Met à jour la quantité d'un article et ajuste le stock | `200`, `404`, `409` |
| `DELETE` | `/api/v1/orders/{orderId}/items/{itemId}` | Retire un article (minimum 1 article conservé) | `200`, `404`, `409` |

### Exemple `POST /api/v1/orders`
```json
{
  "storeId": 1,
  "customer": {
    "id": 10,
    "name": "Amira Trabelsi",
    "email": "amira@esprit.tn",
    "phone": "+216 50 111 222"
  },
  "items": [
    {
      "productId": 1,
      "productName": "Sneakers MarketLab",
      "quantity": 2,
      "unitPrice": 89.00
    }
  ],
  "delivery": {
    "address": "45 Avenue de la Liberté",
    "city": "Tunis",
    "country": "Tunisie",
    "carrier": "Aramex"
  },
  "notes": "Appeler avant passage"
}
```

---

## 2. Stocks & Mouvements (`InventoryController`)

| Méthode | Endpoint | Description | Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/inventory` | Initialise le stock d'un produit (`productId` unique) | `201`, `400`, `403`, `409` |
| `GET` | `/api/v1/inventory?storeId=&page=0&size=20` | Liste paginée des stocks | `200`, `401`, `403` |
| `GET` | `/api/v1/inventory/product/{productId}` | Stock par `productId` (aussi `GET /api/v1/inventory/{productId}`) | `200`, `404` |
| `GET` | `/api/v1/inventory/item/{id}` | Stock par clé primaire `id` | `200`, `404` |
| `GET` | `/api/v1/inventory/{productId}/availability?quantity=1` | Vérifie si `quantityAvailable >= quantity` | `200`, `400`, `404` |
| `GET` | `/api/v1/inventory/low-stock?storeId=` | Liste des produits en alerte de stock bas | `200`, `403` |
| `PATCH` | `/api/v1/inventory/{productId}` | Met à jour la quantité (`PUT /api/v1/stock/{productId}` conservé) | `200`, `400`, `404` |
| `POST` | `/api/v1/inventory/{productId}/adjust` | Ajuste le stock (`+/-`, `POST /api/v1/stock/{productId}/adjust` conservé) | `200`, `404`, `409` |
| `POST` | `/api/v1/inventory/{productId}/movements` | Enregistre un mouvement typé (`IN`, `OUT`, `RESERVATION`, `RELEASE`, `ADJUSTMENT`) | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/inventory/{productId}/movements` | Historique des mouvements d'un produit | `200`, `404` |
| `GET` | `/api/v1/movements` | Historique global des mouvements | `200` |

### Exemple `POST /api/v1/inventory`
```json
{
  "productId": 10,
  "storeId": 1,
  "sku": "SKU-SAC-010",
  "quantityAvailable": 20,
  "minimumQuantity": 5,
  "unitPrice": 145.00
}
```

---

## 3. Livraisons (`DeliveryController`)

| Méthode | Endpoint | Description | Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/deliveries` | Crée une livraison (`orderId` dans le corps) | `201`, `400`, `404`, `409` |
| `POST` | `/api/v1/orders/{orderId}/delivery` | Crée une livraison pour la commande `orderId` | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/deliveries?status=&page=0&size=20` | Liste paginée des livraisons | `200` |
| `GET` | `/api/v1/deliveries/{id}` | Détail d'une livraison | `200`, `404` |
| `GET` | `/api/v1/deliveries/order/{orderId}` | Livraison d'une commande (`GET /api/v1/orders/{orderId}/delivery` conservé) | `200`, `404` |
| `GET` | `/api/v1/deliveries/track/{trackingNumber}` | Suivi par numéro `TRK-...` | `200`, `404` |
| `PATCH` | `/api/v1/deliveries/{id}/status` | Met à jour le statut et synchronise la commande (`SHIPPED` / `DELIVERED`) | `200`, `400`, `404`, `409` |

---

## 4. Format Standard des Erreurs (`ApiErrorResponse`)
```json
{
  "timestamp": "2026-12-26T10:00:00Z",
  "status": 409,
  "error": "Conflict",
  "message": "Stock insuffisant pour le produit 10 (demande: 15, disponible: 3)",
  "path": "/api/v1/orders",
  "validationErrors": null
}
```
