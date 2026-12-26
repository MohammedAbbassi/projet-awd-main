# Plateforme SaaS All-in-One pour Entrepreneurs et Vendeurs en Ligne
> **Projet AWD — Architecture Orientée Microservices (Validation Intermédiaire — Séance 4)**

Une plateforme web SaaS B2B/B2C tout-en-un destinée aux personnes souhaitant lancer une activité (porteurs de projet / débutants) et aux commerçants vendant déjà via les réseaux sociaux (Instagram, Facebook, TikTok). Elle centralise la structuration de projet, la création de marque, la boutique, les commandes, les stocks, le marketing, l'analytique et l'assistance IA.

---

## Répartition de l'Équipe & Responsabilités

| Membre | Pôle & Microservices | Responsabilités Clés |
| :--- | :--- | :--- |
| **Membre 1** | **Architecture & Identity** | Architecture globale, API Gateway, `identity-service` (inscription/connexion, profils, rôles RBAC, sécurité et sessions) |
| **Membre 2** | **Startup & Brand** | `startup-service` (projets de création, objectifs, étapes, tâches) et `brand-service` (identité de marque, logos, ressources visuelles) |
| **Membre 3** | **Store & Operations** | `store-service` (boutiques, catalogue produits, prix) et `order-inventory-service` (commandes, mouvements et alertes de stock) |
| **Membre 4** | **Marketing, Analytics & AI** | `marketing-service` (campagnes, calendrier éditorial), `analytics-service` (indicateurs) et `ai-assistant-service` (assistant IA) |

---

## Architecture Globale du Système

L'architecture suit le principe **Database per Service**, avec un point d'entrée unique via l'**API Gateway** et un bus d'événements asynchrones (**RabbitMQ / Kafka**) pour le découplage entre services :

![Architecture Globale](Documentation/Diagrams/architecture_globale.svg)

---

## Organisation Générale du Dépôt Git

```
projet-awd-main/
├── Backend/                               # Code source des microservices & API Gateway
│   ├── api-gateway/                       # Routage, authentification & limitation de débit
│   ├── identity-service/                  # Comptes, profils, rôles & permissions
│   ├── startup-service/                   # Projets de création, étapes & tâches
│   ├── brand-service/                     # Identité de marque & gestion des médias
│   ├── store-service/                     # Boutiques & catalogue produits
│   ├── order-inventory-service/           # Commandes, expéditions & stocks
│   ├── marketing-service/                 # Campagnes & calendrier éditorial
│   ├── analytics-service/                 # Agrégation des événements & indicateurs
│   └── ai-assistant-service/              # Orchestrateur d'assistance IA
│
├── Frontend/                              # Application Web Responsive (React / Vue / Angular)
│
├── Documentation/                         # Dossiers techniques, diagrammes & présentations
│   ├── Dossier_Technique.md               # Document technique global (Rendu Blackboard)
│   │
│   ├── Diagrams/                          # Diagrammes UML & Architecture (SVG, PDF)
│   │   ├── architecture_globale.svg       # Diagramme d'architecture globale
│   │   ├── use_case_global.svg            # Diagramme de cas d'utilisation général
│   │   ├── Diagramme_Cas_Utilisation.pdf  # Fiche explicative du cas d'utilisation
│   │   └── ...                            # Diagrammes de classes & séquences par microservice
│   │
│   └── Presentation/                      # Supports de soutenance orale (Séance 4)
│
└── README.md                              # Documentation générale du dépôt
```

---

## Workflow Git

- **`main`** : Version stable et présentable.
- **`develop`** : Intégration des fonctionnalités validées.
- **`feature/<nom>`** : Développement d'une fonctionnalité ou d'un microservice.
- **`fix/<nom>`** : Correction ciblée.
- Chaque contribution passe par une **Pull Request**, une revue de code et des tests avant fusion.

---

## Livrables de la Séance 4

- **Diagramme d'Architecture Globale :** [`Documentation/Diagrams/architecture_globale.svg`](Documentation/Diagrams/architecture_globale.svg)
- **Dossier Technique Global :** [`Documentation/Dossier_Technique.md`](Documentation/Dossier_Technique.md)
- **Diagramme de Cas d'Utilisation :** [`Documentation/Diagrams/Diagramme_Cas_Utilisation.pdf`](Documentation/Diagrams/Diagramme_Cas_Utilisation.pdf)

## Intégration Startup Builder + Analytics-Service

Le microservice Startup Builder est intégré dans `Backend/startup-service` et s'enregistre auprès d'Eureka sous le nom logique `startup-service` (port interne `8082`). Le Gateway expose ses endpoints `/api/**` et son OpenAPI via `/startup/v3/api-docs`.

Les deux services conservent leur propre base MySQL et leur propre compte : `startup_builder_db` / `startup_app` pour Startup Builder et `analytics_db` / `analytics_app` pour Analytics. Les bases sont portées par des services MySQL distincts dans Docker Compose. Aucun accès SQL inter-service ni aucune table partagée n'est configuré.

- Démarrer toute la plateforme (Analytics + Startup Builder) : `docker compose up -d --build`
- Copier `.env.example` vers `.env`, définir un mot de passe MySQL fort et renseigner `JWT_SECRET` avec la même valeur que l'Identity Service.

Les deux services démarrent ensemble ; chaque service conserve sa base et son compte MySQL.

Le compte démo du frontend utilise des données simulées pour les modules non connectés. Startup Builder et Analytics appellent leurs vrais backends et nécessitent une session JWT valide émise par le service Identity. La valeur JWT_SECRET du Gateway et du service Analytics doit correspondre à celle du service Identity.

## Startup Builder — microservice autonome

Startup Builder possède ses trois composants séparés :

- **Backend** : `Backend/startup-service`, Spring Boot / Eureka `startup-service`, port `8082`.
- **Frontend dédié** : `Frontend/startup-builder-ui`, application Next.js indépendante, port `3001`.
- **Base de données** : MySQL `startup_builder_db`, compte `startup_app`, volume `startup-db-data`, exposé sur le port hôte `3308`.

Le frontend dédié appelle le Gateway (`http://localhost:8080/api/**`). Le service Startup Builder est seul propriétaire de sa base ; il publie ses événements de projet via RabbitMQ, consommés par Analytics. Le menu Startup de l'application principale redirige vers le frontend dédié.

Lancer le frontend seul en développement :

```powershell
cd Frontend/startup-builder-ui
npm ci
npm run dev
```

Ouvrir `http://localhost:3001`. Pour démarrer le stack Docker complet, utiliser `docker compose up -d --build` depuis la racine du dépôt.
