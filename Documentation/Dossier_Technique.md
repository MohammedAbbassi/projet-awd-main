# Dossier Technique — Plateforme SaaS All-in-One
> **Projet AWD : Architecture Orientée Microservices — Tijara360**  
> **Livrable : Rendu final**  

---

## Sommaire
1. [Description du Sujet & Problématique](#1-description-du-sujet--problématique)
2. [Acteurs & Fonctionnalités par Module](#2-acteurs--fonctionnalités-par-module)
3. [Découpage en Microservices & Responsabilités](#3-découpage-en-microservices--responsabilités)
4. [Données & Propriété (Database per Service)](#4-données--propriété)
5. [Interactions & Protocoles de Communication](#5-interactions--protocoles-de-communication)
6. [Diagramme d'Architecture Globale](#6-diagramme-darchitecture-globale)
7. [API & Contrats d'Échange — Principes](#7-api--contrats-déchange--principes)
8. [Sécurité, Qualité & Choix Technologiques](#8-sécurité-qualité--choix-technologiques)
9. [Organisation Git & Répartition des Responsabilités](#9-organisation-git--répartition-des-responsabilités)

---

## 1. Description du Sujet & Problématique

### Contexte
Le projet consiste à concevoir une plateforme web SaaS tout-en-un destinée aux personnes qui souhaitent lancer une activité (porteurs de projet / débutants) et aux commerçants qui vendent déjà via Instagram, Facebook ou TikTok (Afrique du Nord : Tunisie, Algérie, Maroc, avec possibilité d'extension internationale). Aujourd'hui, ces utilisateurs sont contraints d'utiliser plusieurs outils séparés pour structurer leur idée, créer leur marque, présenter leurs produits, suivre les commandes, gérer les stocks et analyser leurs résultats.

### Proposition de Valeur
> *« De la première idée à la croissance de son activité : les outils essentiels réunis dans une seule plateforme. »*

- **Démarrer :** Guider un débutant dans la structuration de son idée et les premières étapes de lancement.
- **Centraliser :** Regrouper les informations de boutique, produits, commandes, stocks et marketing.
- **Améliorer :** Fournir des indicateurs utiles pour comprendre les performances et identifier des pistes d'amélioration.
- **Faire grandir :** Permettre à l'activité de gagner en organisation et de se développer progressivement (incluant un assistant IA sous contrôle de l'utilisateur).

---

## 2. Acteurs & Fonctionnalités par Module

### 2.1 Les Acteurs
| Acteur | Description | Principales Actions |
| :--- | :--- | :--- |
| **Visiteur** | Personne découvrant la plateforme sans compte | Consulter la présentation, découvrir les offres, créer un compte. |
| **Débutant / Porteur de projet** | Utilisateur souhaitant lancer son premier business | Créer un projet, suivre un parcours guidé, définir son offre, construire sa marque et préparer son lancement. |
| **Vendeur / Entrepreneur** | Utilisateur vendant déjà sur les réseaux sociaux ou via boutique | Gérer boutique, produits, commandes, stocks, clients, campagnes et indicateurs. |
| **Administrateur plateforme** | Responsable de l'exploitation et de la modération | Gérer les comptes, rôles, signalements, paramètres globaux et supervision technique. |

### 2.2 Modules Fonctionnels
- **Startup Builder :** Espace projet, description de l'idée, objectifs, cible, proposition de valeur, étapes et tâches de lancement.
- **Brand Studio :** Nom, slogan, couleurs, éléments d'identité, fichiers de marque, propositions assistées par IA.
- **Store Manager :** Création de boutique, catégories, fiches produits, prix, descriptions, images et statut de publication.
- **Order & Inventory Manager :** Enregistrement/suivi de commandes, mise à jour de statuts, suivi des quantités, mouvements et alertes de stock.
- **Marketing Studio :** Préparation de contenus, calendrier éditorial, suivi des campagnes et résultats.
- **Business Analytics :** Ventes, commandes, produits populaires, indicateurs de performance, filtrage par période.
- **AI Business Assistant :** Réponses aux questions, génération d'idées/textes, aide à l'interprétation des indicateurs.

---

## 3. Découpage en Microservices & Responsabilités

| Microservice | Responsabilité | Exemples de données possédées |
| :--- | :--- | :--- |
| **Identity & Access** | Inscription, connexion, profils, rôles et autorisations. | `User`, `Profile`, `Role`, `Permission`, `Session`, `Consent` |
| **Startup Builder** | Gestion des projets de création et de leur progression. | `Project`, `BusinessIdea`, `Goal`, `Milestone`, `Task`, `ProjectStatus` |
| **Brand Studio** | Gestion de l'identité de marque et de ses ressources. | `Brand`, `BrandName`, `Slogan`, `BrandColor`, `BrandAsset`, `LogoFile` |
| **Store Manager** | Gestion des boutiques et du catalogue produit. | `Store`, `Category`, `Product`, `ProductVariant`, `ProductImage`, `Price` |
| **Order & Inventory** | Gestion des commandes, lignes de commande et stocks. | `Order`, `OrderItem`, `InventoryItem`, `StockMovement`, `ShipmentStatus` |
| **Marketing Studio** | Préparation et suivi des contenus et campagnes marketing. | `Campaign`, `ContentDraft`, `ContentCalendar`, `Channel`, `PublicationStatus` |
| **Analytics** | Agrégation des événements et calcul des indicateurs. | `BusinessEvent`, `SalesMetric`, `TrafficMetric`, `DashboardSnapshot` |
| **AI Assistant** | Orchestration des demandes IA et conservation des échanges utiles. | `Conversation`, `PromptRequest`, `AIResponse`, `UsageRecord` |

**Implémentation (état final) :** les 8 microservices sont livrés en Java 17/21 + Spring Boot, enregistrés dans Eureka (port 5000) et exposés via l'API Gateway Spring Cloud Gateway (port 8085). Chaque service possède son `Dockerfile`, son image est orchestrée par `Backend/docker-compose.yml` et son schéma logique MySQL dédié.

| Service | Port | Stack | Base (schéma logique) | Communication |
| :--- | :---: | :--- | :--- | :--- |
| **Identity & Access** | 8082 | Spring Boot 3, Spring Security, JWT, MySQL | `identity_db` | REST + publie `UserRegistered` |
| **Startup Builder** | 8081 | Spring Boot 3, JPA, MySQL | `startup_db` | REST + publie `ProjectCreated` |
| **Brand Studio** | 8086 | Spring Boot 3, JPA, MySQL | `brand_db` | REST |
| **Store Manager** | 8083 | Spring Boot 3, JPA, MySQL | `store_db` | REST + publie `ProductCreated` |
| **Order & Inventory** | 8084 | Spring Boot 3, JPA, MySQL | `order_inventory_db` | REST + publie `OrderCreated`/`StockLow`, consomme `ProductCreated` |
| **Marketing Studio** | 8088 | Spring Boot 3, JPA, MySQL | `marketing_db` | REST + publie `PostPublished` |
| **Analytics** | 8089 | Spring Boot 3, JPA, MySQL, OpenFeign | `analytics_db` (serveur MySQL dédié) | REST, consomme 4 événements, OpenFeign vers Startup |
| **AI Assistant** | 8087 | Spring Boot 3, MySQL | `ai_assistant_db` | REST |

**Frontend :** application Next.js (React 19 + TypeScript) servie sur le port 3000, avec `Dockerfile` dédié (build standalone) ; elle ne communique qu'avec l'API Gateway (`GATEWAY_URL` / `NEXT_PUBLIC_API_URL`). *Écart connu : le coach recommandait Vue.js ; le frontend existant de l'équipe est conservé en Next.js pour ne pas réécrire l'application.*

> **Note de périmètre :** l'AI Assistant utilise MySQL (`ai_assistant_db`) dans l'implémentation actuelle, conformément au reste de la stack, alors que la présentation mentionnait MongoDB.

---

## 4. Données & Propriété

**Principe fondamental :** Une donnée métier a un seul service propriétaire. Les autres services ne modifient jamais directement sa base ; ils obtiennent les informations par API REST ou via événements asynchrones.

- **Identity :** Seul Identity crée ou modifie les comptes et rôles. Les autres services conservent uniquement l'`userId`.
- **Startup :** Les projets et leur progression appartiennent à Startup Builder.
- **Brand :** Les fichiers médias sont placés en stockage objet compatible S3 ; la base conserve les URLs, métadonnées et droits d'accès.
- **Store :** Le catalogue et les fiches commerciales appartiennent à Store Manager.
- **Order & Inventory :** Gère le cycle de commande et les mouvements de stock en référençant les produits par identifiant.
- **Marketing :** Gère les campagnes et calendriers indépendamment du catalogue.
- **Analytics :** Projections et agrégats en lecture seule (ne remplacent pas les données sources).
- **AI Assistant :** Conservation soumise aux règles de confidentialité et de rétention.

**Implémentation :** MySQL 8 en conteneur(s) — un serveur `mysql-db` (`3308` → `3306`) crée automatiquement un schéma logique par service (`identity_db`, `startup_db`, `brand_db`, `store_db`, `order_inventory_db`, `marketing_db`, `ai_assistant_db`) via `createDatabaseIfNotExist=true`, et un serveur `analytics-db` (`3307` → `3306`) isole `analytics_db` (pas d'accès SQL croisé entre services). Les tests utilisent H2 en profil `h2`. Redis (`6379`) et RabbitMQ (`5672`, console `15672`) complètent la stack.

---

## 5. Interactions & Protocoles de Communication

### 5.1 Communication Synchrone (HTTP/REST + OpenFeign)
Utilisée lorsqu'une réponse immédiate est requise (ex. vérifier un droit d'accès, consulter un détail produit, lancer un appel à l'assistant IA).
- **Point d'entrée unique :** `Frontend → API Gateway → lb://<service> (Eureka)`. Le Gateway, Analytics et Startup Builder utilisent Spring Security OAuth2 Resource Server avec le même issuer/JWK Keycloak (`KEYCLOAK_ISSUER_URI` / `KEYCLOAK_JWK_SET_URI`). Le Gateway ne fait que propager les claims validés dans `X-User-Id` / `X-User-Roles` ; chaque backend vérifie aussi le bearer token. Les routes métiers nécessitent un JWT valide.
- *Exemple — Enregistrement d'une commande :* `Frontend → API Gateway → Order & Inventory`. Le service crée la commande et réserve le stock, et consomme `ProductCreated` pour initialiser le stock produit.
- **Appel inter-services (OpenFeign) :** `analytics-service → startup-builder-service` (`GET /api/projects`) pour enrichir les KPI (`TOTAL_PROJECTS`), avec fallback local si le service est indisponible.
- **Découverte :** tous les services s'enregistrent dans Eureka (`discovery-server`, port 5000) via `lb://`.

### 5.2 Communication Asynchrone (Bus d'Événements : RabbitMQ)
Utilisée pour diffuser un fait métier sans bloquer le service émetteur. Exchange principal `tijara360.events` (topic durable), enveloppe commune `{eventId, type, occurredAt, payload}`.
- **Producteurs :** Identity → `UserRegistered` (`user.registered`) • Startup Builder → `ProjectCreated` (`project.created`) • Store → `ProductCreated` (`store.product.created`) • Order & Inventory → `OrderCreated` / `StockLow` • Marketing → `PostPublished` (`tijara.events` / `marketing.post.published`).
- **Consommateurs :** Analytics ← `UserRegistered`, `ProjectCreated`, `OrderCreated`, `PostPublished` (écoute aussi les exchanges `tijara.events` et `startup.domain.events`) • Order & Inventory ← `ProductCreated` (initialise le stock).
- *Exemple — Création de compte :* `Frontend → API Gateway → Identity`. `Identity` crée le compte puis émet `UserRegistered` ; `Analytics` met à jour ses KPI (`TOTAL_USERS`). L'émission est désactivable par `RABBITMQ_ENABLED=false` et ne bloque jamais la transaction métier.

---

## 6. Diagramme d'Architecture Globale

Le schéma ci-dessous présente le Frontend, l'API Gateway, l'isolation des microservices et de leurs bases de données, le Bus d'événements et les intégrations externes :

![Diagramme d'Architecture Globale](Diagrams/architecture_globale.svg)

*(Format vectoriel disponible dans [`Documentation/Diagrams/architecture_globale.svg`](Diagrams/architecture_globale.svg))*

---

## 7. API & Contrats d'Échange — Principes

Toutes les API sont versionnées (`/api/v1`) et routées par l'API Gateway :

| Service | Exemples d'Endpoints | Usage |
| :--- | :--- | :--- |
| **Identity** | `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`, `GET /api/v1/users/me`, `PATCH /api/v1/users/me` | Créer un compte, ouvrir/rafraîchir une session, consulter et mettre à jour son profil |
| **Startup** | `/api/projects`, `/api/ideas`, `/api/plans`, `/api/goals`, `/api/tasks` | Créer, consulter et mettre à jour un projet |
| **Brand** | `/api/brands/**` (marque + assets) | Gérer une marque et ses ressources |
| **Store** | `/stores/**`, `/products/**` | Gérer boutique et catalogue |
| **Order & Inventory** | `/api/v1/orders`, `/inventory`, `/deliveries`, `/api/v1/stock`, `/movements` | Créer et suivre les commandes, consulter les stocks |
| **Marketing** | `/api/v1/campaigns`, `/contents`, `/posts`, `/api/v1/publications`, `/metrics`, `/performance` | Créer et suivre des campagnes |
| **Analytics** | `GET /analytics/dashboard`, `GET /analytics/sales`, CRUD `/reports`, CRUD `/dashboards`, CRUD `/metrics` | Consulter et gérer indicateurs, rapports asynchrones, dashboards et KPI |
| **AI Assistant** | `/api/ai/chat`, `/api/ai/generate`, `/api/ai/**` | Envoyer une demande à l'assistant et recevoir une réponse |

Les routes sont préfixées par l'URL du Gateway (`http://localhost:8085`) ; toutes exigent `Authorization: Bearer <jwt>` sauf `POST /api/v1/auth/register` et `POST /api/v1/auth/login`. Les erreurs utilisent le format RFC 9457 Problem Details. La collection Postman complète est dans [`Atelier_API_Gateway.postman_collection.json`](Atelier_API_Gateway.postman_collection.json) et Swagger agrégé est exposé par le Gateway (`/swagger-ui.html`).

---

## 8. Sécurité, Qualité & Choix Technologiques

- **Sécurité :** Keycloak OIDC est l'unique issuer de JWT. API Gateway (WebFlux), Analytics et Startup Builder utilisent Spring Security OAuth2 Resource Server avec validation de signature via JWK Set et validation du claim issuer. Les rôles realm/client Keycloak sont convertis en `ROLE_USER`, `ROLE_SELLER`, `ROLE_ADMIN`. Le Gateway propage `X-User-Id` / `X-User-Roles` à titre informatif ; chaque microservice valide aussi le bearer token et ne fait jamais confiance à ces en-têtes seuls. Startup Builder est fail-closed : `APP_SECURITY_ENABLED=false` provoque l'échec du démarrage.
- **Stack implémentée :** Frontend Next.js 15/React 19/TypeScript ; 8 microservices Java Spring Boot 3 (Maven multi-module, Java 17 ou 21) ; API Gateway Spring Cloud Gateway + Resilience4j ; Discovery Eureka ; MySQL 8 (un schéma logique par service, serveur dédié pour Analytics) + Redis + RabbitMQ ; OpenFeign ; Docker + Docker Compose (Dockerfile par service, healthchecks Actuator, frontend conteneurisé en output standalone). Tests d'intégration avec H2.
- **Qualité :** tests d'intégration MockMvc par service (analytics : 17 tests API + 1 test de contexte ; gateway : 7 tests du filtre JWT + 1 test de contexte), builds Maven et `npm run build` vérifiés.
- **Frontend & espaces utilisateurs :** navigation et garde de routes par rôle — **Frontoffice** (`ROLE_USER` débutant : startup, marque, assistant, lecture analytique ; `ROLE_SELLER` vendeur : boutique, campagnes, commandes, stocks, génération de rapports) et **Backoffice** (`ROLE_ADMIN` : administration des comptes via `/app/admin`, CRUD analytique complet rapports/tableaux de bord/KPI). Swagger agrégé accessible depuis le menu utilisateur, les réglages et le backoffice (`http://localhost:8085/swagger-ui.html`).

---

## 9. Organisation Git & Répartition des Responsabilités

- **Workflow Git :** `main` (stable) • branches par service/thème (ex. `Analytics-Service`) • Pull Requests avec revue de code.
- **Équipe (6 Membres) :** Ali Laouini, Louay El May, Maram Bousteni, Nour El Houda Sallemi, Aladin Sliti, Mohammed Abbassi.
  - **Identity & Access + API Gateway :** comptes, rôles, JWT, edge auth, découverte Eureka, Swagger agrégé.
  - **Startup Builder :** projets, idées, business plans, objectifs, tâches.
  - **Brand Studio :** identité visuelle, palettes, logos, assets.
  - **Store Manager :** boutiques, catégories, produits, prix.
  - **Order & Inventory :** commandes, livraisons, stocks, mouvements.
  - **Marketing Studio :** campagnes, contenus, publications.
  - **Analytics :** dashboards, séries de ventes, rapports asynchrones, KPI (consommation RabbitMQ + OpenFeign).
  - **AI Assistant :** conversations, génération de contenu, recommandations.
  - **Frontend Next.js :** interface unique pour tous les modules.
