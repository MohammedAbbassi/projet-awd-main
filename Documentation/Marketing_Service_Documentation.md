# Marketing Studio Service — Documentation Architecture & Intégration (Tijara360)

> **Périmètre :** Microservice **`MARKETING-SERVICE`** (`marketing-service/`) — Projet Architecture Orientée Microservices (ESPRIT AWD / Plateforme SaaS Tijara360).

---

## Table des Matières
1. [Service Overview](#1-service-overview)
2. [Architecture Diagram](#2-architecture-diagram)
3. [Internal Package Architecture](#3-internal-package-architecture)
4. [Database Schema (PostgreSQL & Flyway)](#4-database-schema-postgresql--flyway)
5. [Entity Relationship Diagram (ERD)](#5-entity-relationship-diagram-erd)
6. [REST API Documentation](#6-rest-api-documentation)
7. [Synchronous Communication Diagram](#7-synchronous-communication-diagram)
8. [Asynchronous Communication Diagram](#8-asynchronous-communication-diagram)
9. [RabbitMQ Configuration & Contracts](#9-rabbitmq-configuration--contracts)
10. [Security Architecture (Keycloak & Identity JWT)](#10-security-architecture-keycloak--identity-jwt)
11. [JWT Authentication Workflow](#11-jwt-authentication-workflow)
12. [Eureka Integration](#12-eureka-integration)
13. [API Gateway Routing](#13-api-gateway-routing)
14. [Docker Architecture](#14-docker-architecture)
15. [Environment Variables Reference](#15-environment-variables-reference)
16. [Installation Instructions](#16-installation-instructions)
17. [Execution Instructions](#17-execution-instructions)
18. [Testing Instructions](#18-testing-instructions)
19. [Group Integration Guide](#19-group-integration-guide)

---

## 1. Service Overview

Le microservice **`marketing-service`** (`MARKETING-SERVICE`, port par défaut `8088`) gère l'ensemble du **Marketing Studio** de la plateforme SaaS **Tijara360** :
- **Campagnes marketing (`MarketingCampaign`)** : création, filtrage, cycle de vie (`DRAFT`, `ACTIVE`, `PAUSED`, `COMPLETED`, `CANCELLED`), validation budgétaire et temporelle.
- **Contenus marketing (`MarketingContent`)** : textes, images, carrousels, stories, reels et vidéos rattachés à une campagne.
- **Comptes réseaux sociaux (`SocialAccount`)** : enregistrement, connexion et déconnexion des canaux (`INSTAGRAM`, `FACEBOOK`, `TIKTOK`, `LINKEDIN`, `YOUTUBE`, `OTHER`) sans stockage de secrets OAuth en clair.
- **Publications planifiées (`ScheduledPublication`)** : calendrier éditorial, planification, publication manuelle ou automatique (`@Scheduled`), gestion des tentatives/échecs et annulation.
- **Indicateurs de performance (`PerformanceMetric`)** : suivi de portée (`reach`), `likes`, `comments`, `shares`, calcul automatique du taux d'engagement `((likes + comments + shares) / reach) * 100` (arrondi `HALF_UP` à 2 décimales) et tableaux de bord agrégés.

### Principes architecturaux clés
- **Database per Service :** Base **PostgreSQL** dédiée (`marketing_db`) gérée par **Flyway**.
- **Isolation multi-vendeurs + RBAC :** Chaque ressource est rattachée à `ownerEmail` (avec accès vendeur isolé `ROLE_SELLER` / `ROLE_USER` et supervision transversale `ROLE_ADMIN`).
- **Résilience & Découplage :** Outbox transactionnel (`outbox_events`) vers **RabbitMQ**, `Retry` + `CircuitBreaker` **Resilience4j** sur les appels synchrones, logs corrélés par `X-Correlation-Id`.

---

## 2. Architecture Diagram

```mermaid
flowchart LR
    Client["Frontend Vue.js / Swagger / Postman"]
    GW["API Gateway (:8080)<br/>/api/marketing/** -> lb://MARKETING-SERVICE"]
    Eureka["Eureka Discovery Server (:8761)"]
    KC["Keycloak OIDC / identity-service<br/>JWT RS256 JWKS / HMAC"]
    MS["Marketing Service (:8088)<br/>MARKETING-SERVICE"]
    PG[("PostgreSQL (:5432)<br/>marketing_db + Flyway")]
    RMQ[("RabbitMQ (:5672)<br/>tijara.events + DLX")]
    Store["store-service (:8083)<br/>GET /stores/{id}"]
    Down["analytics-service / notification consumers"]

    Client -->|"HTTP + Bearer JWT + X-Correlation-Id"| GW
    GW -->|"Discovery lookup"| Eureka
    MS -->|"Register & Heartbeat"| Eureka
    GW -->|"lb://MARKETING-SERVICE"| MS
    MS -.->|"Validate JWKS / Issuer"| KC
    MS -->|"JPA / Flyway"| PG
    MS -->|"Sync REST (Timeout + Retry + CB)"| Store
    MS -->|"Outbox Publish AFTER_COMMIT"| RMQ
    RMQ -->|"store.deleted / identity.user.registered"| MS
    RMQ -->|"marketing.*"| Down
```

---

## 3. Internal Package Architecture

```text
com.esprit.awd.marketing
├── MarketingServiceApplication.java       # Bootstrap Spring Boot, @EnableDiscoveryClient, @EnableScheduling
├── config/
│   ├── CorrelationIdFilter.java           # Filtre HTTP X-Correlation-Id + SLF4J MDC
│   ├── HttpClientConfig.java              # Builders RestClient (LoadBalanced & Direct) avec timeouts
│   ├── OpenApiConfig.java                 # Definition OpenAPI 3 / Swagger bearerAuth JWT
│   └── RabbitMQConfig.java                # Exchange tijara.events, DLX tijara.events.dlx, queues & bindings
├── controller/
│   ├── CampaignController.java            # Endpoints /api/v1/campaigns & /api/marketing/campaigns
│   ├── MarketingContentController.java    # Endpoints /contents et /campaigns/{id}/contents
│   ├── PaginationUtils.java               # Allowlist sortBy & construction Pageable securisee
│   ├── PerformanceController.java         # Endpoints /metrics et /performance/overview
│   ├── PublicationController.java         # Endpoints /publications, /posts et /campaigns/{id}/posts
│   └── SocialAccountController.java       # Endpoints /social-accounts
├── dto/                                   # Contrats Request/Response + PageResponse<T> + StoreSummaryDto
├── entity/                                # 6 entites JPA (MarketingCampaign..OutboxEvent) + 4 enums
├── event/
│   ├── DomainEventEnvelope.java           # Enveloppe { eventId, type, occurredAt, payload }
│   ├── MarketingDomainEventListener.java  # @RabbitListener sur marketing.inbound.queue (StoreDeleted, UserRegistered)
│   ├── MarketingEventPublisher.java       # Outbox transactionnel hors TX reseau + Publisher Confirms
│   ├── OutboxCreatedEvent.java            # Evenement Spring interne post-commit
│   └── OutboxDispatchExecutor.java        # Transactions atomiques REQUIRES_NEW (verrouillage, backoff, recovery)
├── exception/                             # GlobalExceptionHandler, ApiErrorResponse, exceptions metier (400/404/409/503)
├── integration/
│   ├── ConfiguredSocialIntegrationClient.java # Frontiere externe sociale (simulation explicite ou non-supporte, CircuitBreaker)
│   ├── SocialMediaIntegrationClient.java      # Interface contrat diffusion sociale
│   └── StoreServiceClient.java                # Client REST synchrone store-service (Retry, CB, Auth ciblee)
├── mapper/
│   └── MarketingMapper.java               # Mapping Entite <-> DTO & PageResponse
├── repository/                            # Interfaces Spring Data JPA & requetes atomiques UPDATE
├── security/
│   ├── JwtService.java                    # Verification HMAC optionnelle compatible identity-service
│   ├── KeycloakJwtAuthenticationConverter.java # Extraction roles + email (ignore email si email_verified=false)
│   ├── MarketingJwtDecoder.java           # Routeur algorithme sans confusion + validation claims unifiee
│   ├── SecurityConfig.java                # OAuth2 Resource Server (iss/aud, fail-fast), RBAC, H2 conditionnel
│   └── SecurityUtils.java                 # Extraction utilisateur courant & assertOwnership
└── service/                               # Logique metier & PublicationDispatchExecutor (claim atomique REQUIRES_NEW)
```

---

## 4. Database Schema (PostgreSQL & Flyway)

La base **`marketing_db`** est initialisée et versionnée par **Flyway** (`spring.jpa.hibernate.ddl-auto=validate`) via 4 scripts incrémentaux :
- [`V1__init_marketing_schema.sql`](file:///c:/Users/med/Desktop/WebPrj/marketing-service/src/main/resources/db/migration/V1__init_marketing_schema.sql) — schéma initial des 6 tables et index de base
- [`V2__add_publication_locking.sql`](file:///c:/Users/med/Desktop/WebPrj/marketing-service/src/main/resources/db/migration/V2__add_publication_locking.sql) — colonne `version` (`@Version`) et index `(status, last_attempt_at)` sur `scheduled_posts`
- [`V3__outbox_locking_and_backoff.sql`](file:///c:/Users/med/Desktop/WebPrj/marketing-service/src/main/resources/db/migration/V3__outbox_locking_and_backoff.sql) — colonnes `version`, `next_attempt_at`, `locked_at` et index sur `outbox_events`
- [`V4__channels_unique_constraint_and_audit.sql`](file:///c:/Users/med/Desktop/WebPrj/marketing-service/src/main/resources/db/migration/V4__channels_unique_constraint_and_audit.sql) — colonnes `created_at`/`updated_at` et contrainte d'unicité `uk_channels_owner_platform_name` sur `channels`

| Table | Rôle | Contraintes / Index clés |
| :--- | :--- | :--- |
| `campaigns` | Campagnes marketing | PK `id` (`IDENTITY`), `budget NUMERIC(15,2) NOT NULL`, `status VARCHAR(255) NOT NULL`, index sur `owner_email`, `store_id`, `status` |
| `marketing_contents` | Supports visuels/éditoriaux | PK `id`, FK `campaign_id -> campaigns(id)`, index sur `campaign_id` |
| `channels` | Comptes réseaux sociaux | PK `id`, `UNIQUE(owner_email, platform, account_name)`, audit `created_at`/`updated_at`, index `owner_email` |
| `scheduled_posts` | Publications planifiées | PK `id`, `@Version`, `PUBLISHING` anti-doublon, FKs `campaign_id`, `content_id`, `social_account_id`, index `(status, scheduled_date)`, `(status, last_attempt_at)` |
| `performance_metrics` | Relevés de performance | PK `id`, FK `publication_id -> scheduled_posts(id)`, `engagement_rate DOUBLE PRECISION` (somme `long`) |
| `outbox_events` | Outbox transactionnel RabbitMQ | PK `id`, `UNIQUE(event_id)`, `@Version`, `PROCESSING` + `locked_at` + `next_attempt_at`, index `(status, next_attempt_at, created_at)`, `(status, locked_at)` |

---

## 5. Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    CAMPAIGNS ||--o{ MARKETING_CONTENTS : "contains"
    CAMPAIGNS ||--o{ SCHEDULED_POSTS : "plans"
    MARKETING_CONTENTS ||--o{ SCHEDULED_POSTS : "used_in"
    CHANNELS ||--o{ SCHEDULED_POSTS : "targets"
    SCHEDULED_POSTS ||--o{ PERFORMANCE_METRICS : "tracks"

    CAMPAIGNS {
        bigint id PK
        bigint store_id
        varchar owner_email
        varchar name
        varchar channel
        varchar objective
        numeric budget
        date start_date
        date end_date
        varchar status
        timestamp created_at
        timestamp updated_at
    }

    MARKETING_CONTENTS {
        bigint id PK
        bigint campaign_id FK
        varchar title
        varchar description
        varchar media_url
        varchar content_type
        timestamp created_at
        timestamp updated_at
    }

    CHANNELS {
        bigint id PK
        bigint store_id
        varchar owner_email
        varchar platform
        varchar account_name
        varchar account_handle
        boolean connected
        timestamp connected_at
        timestamp disconnected_at
    }

    SCHEDULED_POSTS {
        bigint id PK
        bigint campaign_id FK
        bigint content_id FK
        bigint social_account_id FK
        timestamp scheduled_date
        timestamp published_at
        varchar status
        varchar caption
        int attempt_count
        varchar failure_reason
        varchar external_post_id
    }

    PERFORMANCE_METRICS {
        bigint id PK
        bigint publication_id FK
        int reach
        int likes
        int comments
        int shares
        double engagement_rate
        varchar data_source
        timestamp recorded_at
    }

    OUTBOX_EVENTS {
        bigint id PK
        varchar event_id UK
        varchar event_type
        varchar exchange_name
        varchar routing_key
        varchar payload_json
        timestamptz occurred_at
        varchar status
        int attempt_count
    }
```

---

## 6. REST API Documentation

Tous les endpoints métier acceptent les deux préfixes **`/api/v1/...`** et **`/api/marketing/...`** (ex. via API Gateway) et retournent `PageResponse<T>` pour les listes paginées. Documentation interactive OpenAPI disponible sur `/swagger-ui.html` et `/v3/api-docs`.

### Campagnes Marketing (`/campaigns`)
| Méthode | Chemin | Rôles | Description | Codes HTTP |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/marketing/campaigns` | `USER`, `SELLER`, `ADMIN` | Créer une campagne (émet `MarketingCampaignCreated`) | `201`, `400`, `401`, `404` |
| `GET` | `/api/marketing/campaigns` | `USER`, `SELLER`, `ADMIN` | Lister avec pagination & filtres (`status`, `channel`, `storeId`, `search`, `sortBy`) | `200`, `400`, `401` |
| `GET` | `/api/marketing/campaigns/{id}` | `USER`, `SELLER`, `ADMIN` | Consulter une campagne | `200`, `403`, `404` |
| `PUT` | `/api/marketing/campaigns/{id}` | `USER`, `SELLER`, `ADMIN` | Mise à jour complète | `200`, `400`, `403`, `404`, `409` |
| `PATCH` | `/api/marketing/campaigns/{id}` | `USER`, `SELLER`, `ADMIN` | Mise à jour partielle | `200`, `400`, `403`, `404`, `409` |
| `PATCH` | `/api/marketing/campaigns/{id}/status` | `USER`, `SELLER`, `ADMIN` | Transition de statut (`DRAFT`, `ACTIVE`, `PAUSED`, `COMPLETED`, `CANCELLED`) | `200`, `400`, `409` |
| `DELETE` | `/api/marketing/campaigns/{id}` | `USER`, `SELLER`, `ADMIN` | Supprimer une campagne sans publications liées | `204`, `404`, `409` |

### Contenus Marketing (`/contents`)
| Méthode | Chemin | Description | Codes HTTP |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/marketing/campaigns/{campaignId}/contents` | Créer un contenu rattaché à une campagne | `201`, `400`, `404` |
| `GET` | `/api/marketing/campaigns/{campaignId}/contents` | Lister les contenus d'une campagne | `200`, `404` |
| `GET` | `/api/marketing/contents` | Liste paginée et filtrable (`campaignId`, `contentType`, `search`, `sortBy`) | `200`, `400` |
| `GET` | `/api/marketing/contents/{id}` | Consulter un contenu | `200`, `403`, `404` |
| `PUT` | `/api/marketing/contents/{id}` | Modifier intégralement un contenu | `200`, `400`, `404` |
| `PATCH` | `/api/marketing/contents/{id}` | Modifier partiellement un contenu | `200`, `400`, `404` |
| `DELETE` | `/api/marketing/contents/{id}` | Supprimer un contenu non référencé | `204`, `409` |

### Comptes Réseaux Sociaux (`/social-accounts`)
| Méthode | Chemin | Description | Codes HTTP |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/marketing/social-accounts` *(ou `/connect`)* | Enregistrer et connecter un compte social | `201`, `400`, `409` |
| `GET` | `/api/marketing/social-accounts` | Lister (filtres `platform`, `connected`) | `200` |
| `GET` | `/api/marketing/social-accounts/{id}` | Consulter un compte social | `200`, `403`, `404` |
| `PUT` | `/api/marketing/social-accounts/{id}` | Mettre à jour un compte | `200`, `409` |
| `PATCH` | `/api/marketing/social-accounts/{id}/connect` | Reconnecter le compte | `200` |
| `PATCH` | `/api/marketing/social-accounts/{id}/disconnect` | Déconnecter le compte | `200` |
| `DELETE` | `/api/marketing/social-accounts/{id}` | Supprimer un compte sans publications | `204`, `409` |

### Publications Planifiées (`/publications` & `/posts`)
| Méthode | Chemin | Description | Codes HTTP |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/marketing/campaigns/{campaignId}/posts` | Planifier sous campagne (contrat Slide 24 ou UML) | `201`, `400`, `404`, `409` |
| `GET` | `/api/marketing/campaigns/{campaignId}/posts` | Lister les publications d'une campagne | `200` |
| `POST` | `/api/marketing/publications` | Planifier avec `campaignId` dans le corps | `201`, `400`, `409` |
| `GET` | `/api/marketing/publications` *(ou `/posts`)* | Calendrier éditorial paginé et filtrable | `200`, `400` |
| `GET` | `/api/marketing/publications/{id}` *(ou `/posts/{id}`)* | Consulter une publication | `200`, `404` |
| `PUT` / `PATCH` | `/api/marketing/publications/{id}` *(ou `/posts/{id}`)* | Replanifier / modifier avant diffusion | `200`, `409` |
| `POST` / `PATCH` | `/api/marketing/publications/{id}/publish` *(ou `/posts/{id}/publish`)* | Publier + émettre `PostPublished` | `200`, `409` |
| `PATCH` | `/api/marketing/publications/{id}/cancel` *(ou `/posts/{id}/cancel`)* | Annuler une publication | `200`, `409` |
| `DELETE` | `/api/marketing/publications/{id}` *(ou `/posts/{id}`)* | Supprimer une publication | `204`, `404` |

### Suivi des Performances (`/metrics` & `/performance`)
| Méthode | Chemin | Description | Codes HTTP |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/marketing/publications/{publicationId}/metrics` *(ou `/posts/...`)* | Enregistrer un relevé (calcul auto `engagementRate`) | `201`, `400`, `409` |
| `GET` | `/api/marketing/publications/{publicationId}/metrics` | Historique des métriques d'une publication | `200`, `404` |
| `GET` | `/api/marketing/metrics/{metricId}` | Consulter un relevé par ID | `200`, `404` |
| `PUT` | `/api/marketing/metrics/{metricId}` | Mettre à jour et recalculer l'engagement | `200`, `400` |
| `DELETE` | `/api/marketing/metrics/{metricId}` | Supprimer un relevé | `204`, `404` |
| `GET` | `/api/marketing/campaigns/{campaignId}/performance` | KPIs agrégés par réseau pour une campagne | `200`, `404` |
| `GET` | `/api/marketing/performance/overview` | Tableau de bord global vendeur / admin | `200` |

### Endpoints techniques & observabilité
- `GET /actuator/health` *(public — statut uniquement `{"status":"UP"}` pour anonymes/vendeurs ; détails `when-authorized` réservés à `ROLE_ADMIN`)*
- `GET /actuator/info` *(public — nom et version du service)*
- `GET /actuator/metrics/**` et `/actuator/circuitbreakers/**` *(réservé `ROLE_ADMIN`)*

---

## 7. Synchronous Communication Diagram

Cas d'usage métier réel : lors de la création ou modification d'une campagne (`CampaignService`) ou d'un compte social (`SocialAccountService`) associé à un `storeId`, `StoreServiceClient` vérifie l'existence de la boutique auprès de **`store-service`** via Eureka (`lb://store-service`) ou URL directe, avec propagation `Authorization` + `X-Correlation-Id`, timeouts HTTP, `Retry` (GET idempotents uniquement) et `CircuitBreaker` Resilience4j.

```mermaid
sequenceDiagram
    actor Seller as Vendeur (JWT)
    participant MS as Marketing Service
    participant CB as Resilience4j (CB + Retry)
    participant Store as store-service (:8083)

    Seller->>MS: POST /api/marketing/campaigns {storeId: 10, ...}
    MS->>CB: validateStoreExistsIfEnabled(10)
    CB->>Store: GET /stores/10 (Bearer JWT + X-Correlation-Id, timeout 2s/3s)
    alt Boutique trouvee (200 OK)
        Store-->>CB: 200 OK {id, name, ...}
        CB-->>MS: Succes
        MS-->>Seller: 201 Created
    else Boutique inexistante (404 Not Found - sans retry)
        Store-->>CB: 404 Not Found
        CB-->>MS: ResourceNotFoundException
        MS-->>Seller: 404 Not Found (ApiErrorResponse)
    else store-service indisponible / timeout / 5xx
        Store--xCB: ConnectException / 503 (Retry x2 -> Open CB)
        CB-->>MS: Fallback (fail-open: log + continuite | strict: 503 UpstreamServiceException)
    end
```

---

## 8. Asynchronous Communication Diagram

```mermaid
sequenceDiagram
    participant CS as CampaignService / PublicationService
    participant PG as PostgreSQL (marketing_db)
    participant Pub as MarketingEventPublisher
    participant RMQ as RabbitMQ (tijara.events)
    participant Con as MarketingDomainEventListener
    participant DLQ as Dead-Letter Queue (marketing.inbound.dlq)

    Note over CS,Pub: Outbox Transactionnel (Sortant)
    CS->>PG: INSERT campaign/post + INSERT outbox_events (PENDING)
    PG-->>CS: Commit transactionnel
    CS->>Pub: OutboxCreatedEvent (AFTER_COMMIT)
    Pub->>PG: Claim atomique PENDING -> PROCESSING (locked_at)
    Pub->>RMQ: Publish DomainEventEnvelope (Publisher Confirm ACK + mandatory=true)
    RMQ-->>Pub: Correlated ACK
    Pub->>PG: REQUIRES_NEW -> status='SENT' (sinon backoff exponentiel -> FAILED apres max-attempts)

    Note over RMQ,DLQ: Consommation asynchrone & DLQ (Entrant)
    RMQ->>Con: Deliver store.deleted (StoreDeleted) / identity.user.registered
    alt Traitement valide
        Con->>PG: Pause campagnes DRAFT/ACTIVE liees au storeId
    else Message invalide / erreur apres 3 retries
        Con--xRMQ: Reject (default-requeue-rejected=false)
        RMQ->>DLQ: Route vers tijara.events.dlx -> marketing.inbound.dlq
    end
```

---

## 9. RabbitMQ Configuration & Contracts

- **Exchange principal :** `tijara.events` (`TopicExchange`, durable)
- **Dead-Letter Exchange :** `tijara.events.dlx` (`TopicExchange`, durable)
- **Queues :**
  - `marketing.events.queue` (durable) bindée sur `marketing.#`
  - `marketing.inbound.queue` (durable, `x-dead-letter-exchange=tijara.events.dlx`, `x-dead-letter-routing-key=marketing.inbound.dlq`) bindée sur `store.deleted` et `identity.user.registered`
  - `marketing.inbound.dlq` (durable) bindée sur `tijara.events.dlx` avec clé `marketing.inbound.dlq`
- **Résilience AMQP :** Publisher Confirms corrélés (`publisher-confirm-type=correlated`, `publisher-returns=true`, `template.mandatory=true`), verrouillage atomique `PENDING -> PROCESSING` via `OutboxDispatchExecutor`, récupération automatique des verrous `PROCESSING` expirés après crash, backoff exponentiel (`5s..300s`) et passage à `FAILED` au bout de `marketing.outbox.max-attempts=10` ; côté listener : 3 tentatives (`1000ms x 2.0`), `default-requeue-rejected=false`.

### Enveloppe JSON standard (`DomainEventEnvelope`)
```json
{
  "eventId": "uuid",
  "type": "MarketingCampaignCreated | CampaignScheduled | CampaignPublished | PostPublished",
  "occurredAt": "2026-12-23T12:00:00Z",
  "payload": {
    "campaignId": 1,
    "storeId": 10,
    "ownerEmail": "seller@esprit.tn"
  }
}
```

### Événements produits & consommés
| Direction | Event `type` | Routing Key | Déclencheur / Action |
| :--- | :--- | :--- | :--- |
| Produit | `MarketingCampaignCreated` | `marketing.campaign.created` | Création d'une campagne |
| Produit | `CampaignScheduled` | `marketing.campaign.scheduled` | Campagne créée ou passée à `ACTIVE` |
| Produit | `CampaignPublished` | `marketing.campaign.published` | Campagne passée à `COMPLETED` |
| Produit | `PostPublished` | `marketing.post.published` | Diffusion réussie d'une publication |
| Consommé | `StoreDeleted` | `store.deleted` | Met en `PAUSED` les campagnes `DRAFT`/`ACTIVE` du `storeId` |
| Consommé | `UserRegistered` | `identity.user.registered` | Journalise l'initialisation marketing utilisateur |

---

## 10. Security Architecture (Keycloak & Identity JWT)

- **OAuth2 Resource Server stateless (`SecurityConfig` + `@EnableMethodSecurity`)** :
  - **Mode primaire Keycloak (OIDC / RS256) :** validation cryptographique via JWKS (`OAUTH2_ISSUER_URI` ou `OAUTH2_JWK_SET_URI`), validation stricte d'horodatage (`JwtTimestampValidator`), d'émetteur (`OAUTH2_EXPECTED_ISSUER`), d'audience (`OAUTH2_AUDIENCE`) et vérification `email_verified` dans [`KeycloakJwtAuthenticationConverter`](file:///c:/Users/med/Desktop/WebPrj/marketing-service/src/main/java/com/esprit/awd/marketing/security/KeycloakJwtAuthenticationConverter.java).
  - **Mode compatibilité HMAC (`identity-service`) :** option activable (`MARKETING_HMAC_JWT_ENABLED=true` + `JWT_SECRET`, `JWT_REQUIRE_CONFIGURED_SECRET=true` par défaut avec arrêt fail-fast au démarrage si aucune source OIDC/HMAC n'est configurée) routée uniquement pour les jetons `HS*` par [`MarketingJwtDecoder`](file:///c:/Users/med/Desktop/WebPrj/marketing-service/src/main/java/com/esprit/awd/marketing/security/MarketingJwtDecoder.java) avec les mêmes validateurs (`iss`, `aud`, `exp`) et rejet explicite de `alg=none`.
  - **RBAC & Isolation multi-vendeurs :**
    - Endpoints `/api/v1/**` et `/api/marketing/**` exigent un des rôles `USER`, `SELLER`, `ADMIN` (sinon `403 Forbidden`).
    - `/actuator/health` masque les détails techniques sauf pour `ROLE_ADMIN` (`show-details=when-authorized`), `/actuator/metrics/**` et `/actuator/circuitbreakers/**` sont réservés à `ADMIN`, et `/h2-console/**` n'est ouvert que si `spring.h2.console.enabled=true`.
    - `SecurityUtils.assertOwnership(ownerEmail)` isole chaque vendeur sur ses propres données, tout en interdisant même à un `ROLE_ADMIN` de lier une campagne d'un vendeur au compte social d'un autre vendeur (`409 Conflict`).
    - `StoreServiceClient` ne propage `Authorization: Bearer ...` que si `STORE_SERVICE_FORWARD_AUTH_HEADER=true` vers une cible `https` ou un hôte autorisé (`STORE_SERVICE_ALLOWED_AUTH_HOSTS`).

---

## 11. JWT Authentication Workflow

```mermaid
sequenceDiagram
    actor User as Vendeur / Admin
    participant Auth as Keycloak / identity-service
    participant Filter as BearerTokenAuthenticationFilter
    participant Decoder as MarketingJwtDecoder
    participant Conv as KeycloakJwtAuthenticationConverter
    participant Service as Service Layer (SecurityUtils)

    User->>Auth: Authentification (OIDC Login)
    Auth-->>User: Access Token JWT (Bearer)
    User->>Filter: Request + Authorization: Bearer <JWT>
    Filter->>Decoder: decode(token)
    alt alg asymetrique (RS256)
        Decoder->>Decoder: Verifie signature via JWKS / issuer-uri Keycloak
    else alg HS* (si HMAC fallback actif)
        Decoder->>Decoder: Verifie signature via JWT_SECRET partage
    end
    Decoder-->>Filter: Jwt valide
    Filter->>Conv: convert(jwt) -> email/preferred_username/sub + ROLE_*
    Conv-->>Filter: JwtAuthenticationToken
    Filter->>Service: Autorisation RBAC (401 / 403 sinon)
    Service->>Service: assertOwnership(ownerEmail) ou isAdmin()
```

---

## 12. Eureka Integration

- **Nom logique enregistré :** `MARKETING-SERVICE` (`spring.application.name=marketing-service`).
- **Configuration externalisée :**
  - `EUREKA_ENABLED` (`true` par défaut, `false` en test isolé)
  - `EUREKA_URL` (`http://localhost:8761/eureka/` en local, `http://eureka-server:8761/eureka/` sous profil `docker`)
  - `EUREKA_PREFER_IP`, `EUREKA_INSTANCE_IP`, `EUREKA_INSTANCE_HOST` (profil `docker` utilise `hostname=marketing-service` et `prefer-ip-address=false` pour la résolution DNS inter-conteneurs).

---

## 13. API Gateway Routing

Tous les contrôleurs de `marketing-service` exposent nativement les deux préfixes **`/api/v1/...`** et **`/api/marketing/...`**. Aucune réécriture (`RewritePath`) vers `/api/v1/**` n'est donc requise pour `/api/marketing/**` dans l'API Gateway partagé :

```properties
# Proposition à ajouter dans api-gateway/src/main/resources/application.properties :
spring.cloud.gateway.routes[3].id=marketing-api-alias
spring.cloud.gateway.routes[3].uri=lb://MARKETING-SERVICE
spring.cloud.gateway.routes[3].predicates[0]=Path=/api/marketing/**
```

- **CORS par couche :** lorsque `marketing-service` est placé derrière l'API Gateway (qui gère déjà `globalcors`), définir `MARKETING_CORS_ENABLED=false` (activé automatiquement dans le profil `docker`) pour éviter les en-têtes `Access-Control-Allow-Origin` dupliqués.

---

## 14. Docker Architecture

Le dossier `marketing-service/` contient un environnement Docker autonome (`Dockerfile` multi-stage `maven:3.9.9-eclipse-temurin-17` -> `eclipse-temurin:17-jre-alpine` non-root + `.dockerignore` + `docker-compose.yml`) prêt à être intégré au `docker-compose.yml` global du groupe :
- **`postgres-marketing`** (`postgres:16-alpine`) — base `marketing_db`, volume persistant `marketing_pgdata`, exposé en local sur `5433:5432` (pas de conflit avec PostgreSQL local `5432`), healthcheck `pg_isready`.
- **`rabbitmq`** (`rabbitmq:3.13-management-alpine`) — ports `5672` & console `15672`, volume `marketing_rabbitmq_data`, healthcheck `rabbitmq-diagnostics`.
- **`keycloak`** *(profil optionnel `--profile keycloak`)* — `quay.io/keycloak/keycloak:26.0` sur `8180:8080` avec healthcheck sur `:9000/health/ready`.
- **`marketing-service`** — construit depuis `marketing-service/Dockerfile`, démarre après santé `postgres-marketing` et `rabbitmq`, profil `docker` (`hostname=marketing-service` sans IP factice), healthcheck sur `/actuator/health`.

---

## 15. Environment Variables Reference

| Variable | Valeur par défaut / Exemple | Description |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | `docker` / `h2` | Profil actif (`docker` pour résolution Eureka Docker, `h2` pour H2 local) |
| `SERVER_PORT` | `8088` | Port HTTP du service |
| `DB_URL` | `jdbc:postgresql://localhost:5432/marketing_db` | URL JDBC PostgreSQL |
| `DB_USERNAME` | `postgres` | Utilisateur PostgreSQL |
| `DB_PASSWORD` | *(requis)* | Mot de passe PostgreSQL (jamais codé en dur) |
| `JPA_DDL_AUTO` | `validate` | Mode Hibernate DDL |
| `FLYWAY_ENABLED` | `true` | Active les migrations Flyway (`V1` à `V4`) |
| `EUREKA_ENABLED` | `true` | Active l'enregistrement Eureka |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | URL du serveur Eureka |
| `OAUTH2_ISSUER_URI` | *(vide)* | URI du realm Keycloak (`https://<host>/realms/<realm>`) |
| `OAUTH2_JWK_SET_URI` | *(vide)* | URI JWKS Keycloak alternative |
| `OAUTH2_EXPECTED_ISSUER` | `${OAUTH2_ISSUER_URI}` | Émetteur (`iss`) attendu dans les jetons JWT |
| `OAUTH2_AUDIENCE` | *(vide)* | Audience(s) (`aud`) attendue(s), séparées par virgules |
| `OAUTH2_CLIENT_ID` | *(vide)* | Client ID Keycloak pour `resource_access.<client>.roles` |
| `MARKETING_HMAC_JWT_ENABLED` | `true` (`false` si Keycloak seul) | Compatibilité HMAC `identity-service` |
| `JWT_SECRET` | *(requis si strict/HMAC)* | Secret HMAC partagé (>= 32 octets) |
| `JWT_REQUIRE_CONFIGURED_SECRET` | `true` (`false` sous profil `h2`) | Exige `JWT_SECRET` ou OAuth2 au démarrage (fail-fast) |
| `RABBITMQ_HOST` / `PORT` / `USER` / `PASSWORD` | `localhost` / `5672` | Configuration AMQP RabbitMQ |
| `RABBITMQ_ENABLED` | `true` | Active publication et écoute RabbitMQ |
| `OUTBOX_CONFIRM_ENABLED` | `true` | Active la vérification des Publisher Confirms RabbitMQ |
| `STORE_SERVICE_URL` | `http://store-service` | URL/serviceId de `store-service` |
| `STORE_SERVICE_DISCOVERY_ENABLED` | `true` | `true` = Eureka `lb://`, `false` = HTTP direct |
| `STORE_SERVICE_FORWARD_AUTH_HEADER` | `true` | Propage le Bearer JWT uniquement vers `https` ou hôtes autorisés |
| `STORE_VALIDATION_ENABLED` | `false` | Active validation synchrone du `storeId` |
| `STORE_VALIDATION_FAIL_OPEN` | `true` | `true` = dégradation gracieuse, `false` = renvoie `503` |
| `MARKETING_CORS_ENABLED` | `true` (`false` derrière Gateway) | Active CORS côté microservice |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,...` | Origines Frontend autorisées |

---

## 16. Installation Instructions

### Prérequis
- **JDK 17** (`C:\Program Files\Java\jdk-17`)
- **Apache Maven 3.9+**
- **Docker & Docker Compose** (recommandé) ou **PostgreSQL 17** local + **RabbitMQ**

### Cloner et préparer
```bash
git clone <url-du-depot>
cd WebPrj
git checkout Marketing-Studio-Service
```

---

## 17. Execution Instructions

### Option A — Exécution Docker autonome (PostgreSQL + RabbitMQ + Marketing Service)
```bash
cd marketing-service
cp .env.example .env
# Editer .env et definir DB_PASSWORD, RABBITMQ_PASSWORD, JWT_SECRET
docker compose up -d --build
```
*(Pour lancer aussi un serveur Keycloak de test local : `docker compose --profile keycloak up -d --build`.)*

### Option B — Exécution locale sur PostgreSQL existant
```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/marketing_db"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<votre-mot-de-passe>"
$env:JWT_SECRET = "<secret-32-caracteres-minimum>"
mvn -f marketing-service/pom.xml spring-boot:run
```

---

## 18. Testing Instructions

```bash
# Suite complète JUnit (33 tests sur 9 classes : Mockito, Flyway V1-V4 @DataJpaTest, JWT iss/aud/alg/email_verified, Resilience4j HttpServer, concurrence, Outbox)
mvn -f marketing-service/pom.xml test
```

- Vérification santé conteneurisée : `curl http://localhost:8088/actuator/health`
- Swagger UI : `http://localhost:8088/swagger-ui.html` (ou `http://localhost:8080/swagger-ui.html` via API Gateway)

---

## 19. Group Integration Guide

Pour intégrer `MARKETING-SERVICE` dans le `docker-compose.yml` et l'infrastructure globale du groupe, l'équipe doit fournir / aligner les éléments suivants :

1. **Identité & Sécurité (Membre 1) :**
   - Soit l'**URL du realm Keycloak** (`OAUTH2_ISSUER_URI` et optionnellement `OAUTH2_CLIENT_ID`), et mettre `MARKETING_HMAC_JWT_ENABLED=false` ;
   - Soit le **`JWT_SECRET` partagé** d'`identity-service` si l'équipe conserve des jetons HMAC HS256/HS512 (`MARKETING_HMAC_JWT_ENABLED=true`).
   - Les claims attendus incluent le rôle (`ROLE_USER`, `ROLE_SELLER`, `ROLE_ADMIN` dans `realm_access.roles` ou `roles`) et l'email (`email`, `preferred_username` ou `sub`).
2. **Service Discovery & API Gateway (Membre 1) :**
   - Déclarer la route `/api/marketing/** -> lb://MARKETING-SERVICE` dans l'API Gateway global.
   - Passer `EUREKA_ENABLED=true`, `EUREKA_URL=http://<eureka-host>:8761/eureka/`, `SPRING_PROFILES_ACTIVE=docker`, `MARKETING_CORS_ENABLED=false`.
3. **Store Service (Membre 3) :**
   - Confirmer que `store-service` est enregistré dans Eureka sous `STORE-SERVICE` et expose `GET /stores/{id}` (et `GET /stores/{storeId}/products`), puis activer `STORE_VALIDATION_ENABLED=true`.
   - Optionnel : publier `StoreDeleted` (routing key `store.deleted`, payload `{"storeId": <id>}`) sur `tijara.events` pour déclencher la mise en pause automatique des campagnes liées.
4. **Bus d'événements RabbitMQ (Global) :**
   - Pointer `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD` vers le broker partagé (`tijara.events`) afin que `analytics-service` consomme `marketing.campaign.created`, `marketing.campaign.scheduled`, `marketing.campaign.published`, et `marketing.post.published`.
