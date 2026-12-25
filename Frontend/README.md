# Tijara360 Marketing Studio — Next.js Frontend

Interface web **Next.js (App Router + TypeScript + React 19)** du microservice **MARKETING-SERVICE** (`marketing-service`), connectee exclusivement a travers **Spring Cloud API Gateway (`http://localhost:8080`)** et **Eureka Service Discovery (`http://localhost:8761`)**.

---

## Architecture & Integration Microservices

| Composant | Port | Role | URL / Route |
| :--- | :--- | :--- | :--- |
| **Next.js Frontend** | `3000` | UI App Router (React 19 + TypeScript) | http://localhost:3000 |
| **API Gateway** | `8080` | Point d'entree REST (`lb://MARKETING-SERVICE`) & CORS | http://localhost:8080/api/v1/... |
| **Marketing Service** | `8088` | API Metier Marketing + Outbox RabbitMQ + Resilience4j | http://localhost:8088 |
| **Eureka Server** | `8761` | Annuaire de services (`MARKETING-SERVICE`, `API-GATEWAY`) | http://localhost:8761 |
| **Keycloak OIDC (optionnel)** | `8180` | Authentification PKCE RS256 + Fallback Dev HS256 JWT | http://localhost:8180/realms/tijara360 |

Les routes `/gateway-actuator/*` et `/marketing-actuator/*` sont proxifiees cote serveur par Next.js (`next.config.ts`) vers `http://localhost:8080/actuator/*` et `http://localhost:8088/actuator/*` afin d'eviter tout blocage CORS lors du monitoring admin.

---

## Fonctionnalites & Pages (`src/app/`)

- `/login` : Connexion **Keycloak OIDC PKCE (S256)** ou mode **Dev JWT** (coller un Bearer JWT ou signer localement un token HS256 via Web Crypto API avec votre `JWT_SECRET` — aucun secret n'est stocke en dur dans le code).
- `/dashboard` : Vue d'ensemble temps reel (`GET /api/v1/performance/overview`), campagnes recentes et prochaines publications.
- `/campaigns` & `/campaigns/[id]` : Liste paginee/filtree (`status`, `channel`, `storeId`, `search`), creation, edition, transitions de statut (`DRAFT`, `ACTIVE`, `PAUSED`, `COMPLETED`, `CANCELLED`), suppression, onglet contenus & publications par campagne.
- `/contents` : Bibliotheque de contenus promotionnels (`IMAGE`, `VIDEO`, `CAROUSEL`, `TEXT`, `STORY`) relies aux campagnes.
- `/social-accounts` : Gestion des comptes sociaux (`INSTAGRAM`, `FACEBOOK`, `TIKTOK`, `LINKEDIN`, `X`), connexion OAuth simulee, reconnexion et deconnexion.
- `/publications` : Planification, filtre par plage horaire/statut/plateforme, edition date/legende, publication immediate (`POST .../publish`), annulation et saisie rapide des metriques.
- `/performance` : KPIs globaux (`reach`, `likes`, `comments`, `shares`, taux d'engagement), repartition par plateforme et detail par campagne.
- `/admin/observability` *(reserve `ROLE_ADMIN`)* : Sante Gateway & Marketing Service via Actuator, etat des circuit breakers Resilience4j, table des routes Gateway, explorateur `/actuator/metrics` et `/actuator/info`.
- `/forbidden` : Page de blocage RBAC (403).

---

## Prerequis & Demarrage

### 1. Configuration locale (optionnelle)

Copier `.env.local.example` vers `.env.local` si vous utilisez d'autres ports ou un serveur Keycloak specifique :

```powershell
cd Frontend
Copy-Item .env.local.example .env.local
```

Variables supportees :
- `NEXT_PUBLIC_API_BASE_URL` (defaut `http://localhost:8080/api/v1`)
- `NEXT_PUBLIC_KEYCLOAK_URL`, `NEXT_PUBLIC_KEYCLOAK_REALM`, `NEXT_PUBLIC_KEYCLOAK_CLIENT_ID`
- `NEXT_PUBLIC_GATEWAY_ORIGIN` (`http://localhost:8080`), `MARKETING_DIRECT_ORIGIN` (`http://localhost:8088`)

### 2. Lancer l'application en developpement

```powershell
cd Frontend
npm install
npm run dev
```

Ouvrir http://localhost:3000 (redirection automatique vers `/dashboard` ou `/login`).

### 3. Commandes de verification

```powershell
npm run typecheck   # Verification TypeScript stricte (tsc --noEmit)
npm run lint        # ESLint Next.js (core-web-vitals + typescript)
npm test            # Tests unitaires Vitest (JWT + client HTTP / API)
npm run build       # Build de production Next.js
```
