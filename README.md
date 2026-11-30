# Tijara360 – Store Service

Microservice de gestion des boutiques, catégories et produits.

## Stack proposée
Java 21, Spring Boot 3.4.5, Spring Data JPA, MySQL 8, Eureka Client, RabbitMQ, springdoc OpenAPI.
Le ZIP fourni par l'équipe ne contenait que des dossiers `.gitkeep`; ces versions sont donc une base autonome proposée, à aligner avec les autres services avant fusion.

## Démarrage
1. Installer Java 21, Maven et Docker.
2. Démarrer MySQL et RabbitMQ: `docker compose up -d`
3. Créer/laisser créer la base `tijara_store`. Par défaut, le mot de passe MySQL est `root` (modifiable avec `DB_PASSWORD`).
4. Si Eureka n'est pas lancé sur `localhost:8761`, définir `EUREKA_URL` vers votre serveur ou désactiver temporairement le client Eureka dans application.yml.
5. Lancer: `mvn spring-boot:run`

Le conteneur MySQL expose le port hôte 3307. Adapter l'URL datasource de `application.yml` à `localhost:3307` si vous utilisez le docker-compose fourni. Si MySQL est installé localement sur 3306, conserver 3306.

## Swagger
http://localhost:8083/swagger-ui.html

## Endpoints
- `POST /stores`
- `GET /stores`
- `GET /stores/{id}`
- `DELETE /stores/{id}`
- `POST /stores/{storeId}/categories`
- `GET /stores/{storeId}/categories`
- `POST /stores/{storeId}/products`
- `GET /stores/{storeId}/products?page=0&size=10&category=1`
- `PUT /products/{id}`
- `DELETE /products/{id}`

### Créer une boutique
```json
{"name":"Ma boutique","description":"Boutique de démonstration","imageUrl":null}
```

### Créer une catégorie
```json
{"name":"Accessoires","description":"Accessoires divers"}
```

### Créer un produit
```json
{"title":"Sac à main","price":89.90,"categoryId":1,"description":"Sac élégant","imageUrl":null}
```

### Modifier un produit
```json
{"title":"Sac à main premium","price":99.90,"status":"ACTIVE","categoryId":1,"description":"Mise à jour","imageUrl":null}
```

## RabbitMQ
À la création d'un produit, le service publie un événement `ProductCreated` sur l'exchange `tijara.events`, routing key `store.product.created`, avec l'enveloppe `{eventId,type,occurredAt,payload}`. Le contrat exact (exchange/routing key et champs) doit être confirmé avec le membre Order & Inventory. En cas d'indisponibilité du broker, la création produit reste possible, mais l'événement est perdu (à remplacer par un outbox pattern pour une garantie de livraison).

## API Gateway
La présentation indique le préfixe public `/api/v1` et le routage via Gateway. L'URI de route doit être alignée avec la configuration réelle de votre Gateway. Exemple de chemin côté service: `/stores/**` et `/products/**`.

## Limites à traiter avant production
- La vérification JWT est supposée faite par l'API Gateway; ce service ne valide pas lui-même le token.
- Ajouter l'autorisation par propriétaire de boutique, l'upload d'images, les tests d'intégration et un mécanisme outbox pour RabbitMQ.
