# Plateforme SaaS All-in-One pour Entrepreneurs et Vendeurs en Ligne
> **Projet AWD â€” Architecture OrientÃ©e Microservices (Validation IntermÃ©diaire â€” SÃ©ance 4)**

Une plateforme web SaaS B2B/B2C tout-en-un destinÃ©e aux personnes souhaitant lancer une activitÃ© (porteurs de projet / dÃ©butants) et aux commerÃ§ants vendant dÃ©jÃ  via les rÃ©seaux sociaux (Instagram, Facebook, TikTok). Elle centralise la structuration de projet, la crÃ©ation de marque, la boutique, les commandes, les stocks, le marketing, l'analytique et l'assistance IA.

---

## RÃ©partition de l'Ã‰quipe & ResponsabilitÃ©s

| Membre | PÃ´le & Microservices | ResponsabilitÃ©s ClÃ©s |
| :--- | :--- | :--- |
| **Membre 1** | **Architecture & Identity** | Architecture globale, API Gateway, `identity-service` (inscription/connexion, profils, rÃ´les RBAC, sÃ©curitÃ© et sessions) |
| **Membre 2** | **Startup & Brand** | `startup-service` (projets de crÃ©ation, objectifs, Ã©tapes, tÃ¢ches) et `brand-service` (identitÃ© de marque, logos, ressources visuelles) |
| **Membre 3** | **Store & Operations** | `store-service` (boutiques, catalogue produits, prix) et `order-inventory-service` (commandes, mouvements et alertes de stock) |
| **Membre 4** | **Marketing, Analytics & AI** | `marketing-service` (campagnes, calendrier Ã©ditorial), `analytics-service` (indicateurs) et `ai-assistant-service` (assistant IA) |

---

## Architecture Globale du SystÃ¨me

L'architecture suit le principe **Database per Service**, avec un point d'entrÃ©e unique via l'**API Gateway** et un bus d'Ã©vÃ©nements asynchrones (**RabbitMQ / Kafka**) pour le dÃ©couplage entre services :

![Architecture Globale](Documentation/Diagrams/architecture_globale.svg)

---

## Organisation GÃ©nÃ©rale du DÃ©pÃ´t Git

```
projet-awd-main/
â”œâ”€â”€ Backend/                               # Code source des microservices & API Gateway
â”‚   â”œâ”€â”€ api-gateway/                       # Routage, authentification & limitation de dÃ©bit
â”‚   â”œâ”€â”€ identity-service/                  # Comptes, profils, rÃ´les & permissions
â”‚   â”œâ”€â”€ startup-service/                   # Projets de crÃ©ation, Ã©tapes & tÃ¢ches
â”‚   â”œâ”€â”€ brand-service/                     # IdentitÃ© de marque & gestion des mÃ©dias
â”‚   â”œâ”€â”€ store-service/                     # Boutiques & catalogue produits
â”‚   â”œâ”€â”€ order-inventory-service/           # Commandes, expÃ©ditions & stocks
â”‚   â”œâ”€â”€ marketing-service/                 # Campagnes & calendrier Ã©ditorial
â”‚   â”œâ”€â”€ analytics-service/                 # AgrÃ©gation des Ã©vÃ©nements & indicateurs
â”‚   â””â”€â”€ ai-assistant-service/              # Orchestrateur d'assistance IA
â”‚
â”œâ”€â”€ Frontend/                              # Application Web Responsive (React / Vue / Angular)
â”‚
â”œâ”€â”€ Documentation/                         # Dossiers techniques, diagrammes & prÃ©sentations
â”‚   â”œâ”€â”€ Dossier_Technique.md               # Document technique global (Rendu Blackboard)
â”‚   â”‚
â”‚   â”œâ”€â”€ Diagrams/                          # Diagrammes UML & Architecture (SVG, PDF)
â”‚   â”‚   â”œâ”€â”€ architecture_globale.svg       # Diagramme d'architecture globale
â”‚   â”‚   â”œâ”€â”€ use_case_global.svg            # Diagramme de cas d'utilisation gÃ©nÃ©ral
â”‚   â”‚   â”œâ”€â”€ Diagramme_Cas_Utilisation.pdf  # Fiche explicative du cas d'utilisation
â”‚   â”‚   â””â”€â”€ ...                            # Diagrammes de classes & sÃ©quences par microservice
â”‚   â”‚
â”‚   â””â”€â”€ Presentation/                      # Supports de soutenance orale (SÃ©ance 4)
â”‚
â””â”€â”€ README.md                              # Documentation gÃ©nÃ©rale du dÃ©pÃ´t
```

---

## Workflow Git

- **`main`** : Version stable et prÃ©sentable.
- **`develop`** : IntÃ©gration des fonctionnalitÃ©s validÃ©es.
- **`feature/<nom>`** : DÃ©veloppement d'une fonctionnalitÃ© ou d'un microservice.
- **`fix/<nom>`** : Correction ciblÃ©e.
- Chaque contribution passe par une **Pull Request**, une revue de code et des tests avant fusion.

---

## Livrables de la SÃ©ance 4

- **Diagramme d'Architecture Globale :** [`Documentation/Diagrams/architecture_globale.svg`](Documentation/Diagrams/architecture_globale.svg)
- **Dossier Technique Global :** [`Documentation/Dossier_Technique.md`](Documentation/Dossier_Technique.md)
- **Diagramme de Cas d'Utilisation :** [`Documentation/Diagrams/Diagramme_Cas_Utilisation.pdf`](Documentation/Diagrams/Diagramme_Cas_Utilisation.pdf)

## IntÃ©gration Startup Builder + Analytics-Service

Le microservice Startup Builder est intÃ©grÃ© dans `Backend/startup-service` et s'enregistre auprÃ¨s d'Eureka sous le nom logique `startup-service` (port interne `8082`). Le Gateway expose ses endpoints `/api/**` et son OpenAPI via `/startup/v3/api-docs`.

Les deux services conservent leur propre base MySQL et leur propre compte : `startup_builder_db` / `startup_app` pour Startup Builder et `analytics_db` / `analytics_app` pour Analytics. Les bases sont portÃ©es par des services MySQL distincts dans Docker Compose. Aucun accÃ¨s SQL inter-service ni aucune table partagÃ©e n'est configurÃ©.

- Copier `.env.example` vers `.env`, puis renseigner les mots de passe MySQL/RabbitMQ et les identifiants d'administration Keycloak.
- Lancer la plateforme locale : `docker compose up -d --build`.

Keycloak est l'unique fournisseur OAuth2/OIDC de la plateforme. Le Gateway, Startup Builder et Analytics valident les JWT du mÃªme realm via son issuer et son JWK Set. Aucun secret HMAC `JWT_SECRET` n'est utilisÃ© par ces trois services. Le realm `tijara360` et les rÃ´les `USER`, `SELLER`, `ADMIN` sont importÃ©s depuis `config/keycloak/tijara360-realm.json` sans utilisateur de dÃ©monstration ni mot de passe prÃ©configurÃ©.

Le compte dÃ©mo du frontend principal reste limitÃ© aux modules avec donnÃ©es simulÃ©es. Les routes Analytics et Startup Builder refusent le jeton dÃ©mo et requiÃ¨rent un vÃ©ritable access token Keycloak.

## Startup Builder â€” microservice autonome

Startup Builder possÃ¨de ses trois composants sÃ©parÃ©s :

- **Backend** : `Backend/startup-service`, Spring Boot / Eureka `startup-service`, port `8082`.
- **Frontend dÃ©diÃ©** : `Frontend/startup-builder-ui`, application Next.js indÃ©pendante, port `3001`.
- **Base de donnÃ©es** : MySQL `startup_builder_db`, compte `startup_app`, volume `startup-db-data`, accessible uniquement sur le rÃ©seau Docker interne.

Le frontend dÃ©diÃ© appelle uniquement le Gateway (`http://localhost:8080/api/**`). Le service Startup Builder est seul propriÃ©taire de sa base ; il publie ses Ã©vÃ©nements de projet via RabbitMQ, consommÃ©s par Analytics. Le menu Startup de l'application principale redirige vers le frontend dÃ©diÃ©. Les ports des backends, bases et Eureka ne sont pas publiÃ©s sur l'hÃ´te.

Lancer le frontend seul en dÃ©veloppement :

```powershell
cd Frontend/startup-builder-ui
npm ci
npm run dev
```

Ouvrir `http://localhost:3001`. Pour dÃ©marrer le stack Docker complet, utiliser `docker compose up -d --build` depuis la racine du dÃ©pÃ´t.

Keycloak Admin Console : `http://localhost:8180` (publication limitÃ©e Ã  `127.0.0.1`, pour l'administration et les essais locaux). L'issuer des tokens est `KEYCLOAK_ISSUER_URI` et doit correspondre exactement au claim `iss`. Les trois Resource Servers rÃ©cupÃ¨rent les clÃ©s via l'URL JWK interne Docker. Ne jamais dÃ©finir `APP_SECURITY_ENABLED=false`.
## Analytics — microservice autonome

Analytics possède ses trois composants séparés :

- **Backend** : Backend/analytics-service, Spring Boot / Eureka analytics-service, port interne 8087.
- **Frontend dédié** : Frontend/analytics-ui, application Next.js indépendante, port 3002.
- **Base de données** : MySQL analytics_db, compte analytics_app, volume analytics-db-data, réseau Docker interne.

Le frontend Analytics appelle uniquement le Gateway (http://localhost:8080) pour les routes /analytics/**, /reports/**, /dashboards/** et /metrics/**. Il utilise le même jeton d'accès Keycloak que Startup Builder, mais conserve son interface et son déploiement indépendants.
