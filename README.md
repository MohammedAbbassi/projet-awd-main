# Plateforme SaaS All-in-One pour Entrepreneurs et Vendeurs en Ligne
> **Projet AWD ΓÇö Architecture Orient├⌐e Microservices (Validation Interm├⌐diaire ΓÇö S├⌐ance 4)**

Une plateforme web SaaS B2B/B2C tout-en-un destin├⌐e aux personnes souhaitant lancer une activit├⌐ (porteurs de projet / d├⌐butants) et aux commer├ºants vendant d├⌐j├á via les r├⌐seaux sociaux (Instagram, Facebook, TikTok). Elle centralise la structuration de projet, la cr├⌐ation de marque, la boutique, les commandes, les stocks, le marketing, l'analytique et l'assistance IA.

---

## R├⌐partition de l'├ëquipe & Responsabilit├⌐s

| Membre | P├┤le & Microservices | Responsabilit├⌐s Cl├⌐s |
| :--- | :--- | :--- |
| **Membre 1** | **Architecture & Identity** | Architecture globale, API Gateway, `identity-service` (inscription/connexion, profils, r├┤les RBAC, s├⌐curit├⌐ et sessions) |
| **Membre 2** | **Startup & Brand** | `startup-service` (projets de cr├⌐ation, objectifs, ├⌐tapes, t├óches) et `brand-service` (identit├⌐ de marque, logos, ressources visuelles) |
| **Membre 3** | **Store & Operations** | `store-service` (boutiques, catalogue produits, prix) et `order-inventory-service` (commandes, mouvements et alertes de stock) |
| **Membre 4** | **Marketing, Analytics & AI** | `marketing-service` (campagnes, calendrier ├⌐ditorial), `analytics-service` (indicateurs) et `ai-assistant-service` (assistant IA) |

---

## Architecture Globale du Syst├¿me

L'architecture suit le principe **Database per Service**, avec un point d'entr├⌐e unique via l'**API Gateway** et un bus d'├⌐v├⌐nements asynchrones (**RabbitMQ / Kafka**) pour le d├⌐couplage entre services :

![Architecture Globale](Documentation/Diagrams/architecture_globale.svg)

---

## Organisation G├⌐n├⌐rale du D├⌐p├┤t Git

```
projet-awd-main/
Γö£ΓöÇΓöÇ Backend/                               # Code source des microservices & API Gateway
Γöé   Γö£ΓöÇΓöÇ api-gateway/                       # Routage, authentification & limitation de d├⌐bit
Γöé   Γö£ΓöÇΓöÇ identity-service/                  # Comptes, profils, r├┤les & permissions
Γöé   Γö£ΓöÇΓöÇ startup-service/                   # Projets de cr├⌐ation, ├⌐tapes & t├óches
Γöé   Γö£ΓöÇΓöÇ brand-service/                     # Identit├⌐ de marque & gestion des m├⌐dias
Γöé   Γö£ΓöÇΓöÇ store-service/                     # Boutiques & catalogue produits
Γöé   Γö£ΓöÇΓöÇ order-inventory-service/           # Commandes, exp├⌐ditions & stocks
Γöé   Γö£ΓöÇΓöÇ marketing-service/                 # Campagnes & calendrier ├⌐ditorial
Γöé   Γö£ΓöÇΓöÇ analytics-service/                 # Agr├⌐gation des ├⌐v├⌐nements & indicateurs
Γöé   ΓööΓöÇΓöÇ ai-assistant-service/              # Orchestrateur d'assistance IA
Γöé
Γö£ΓöÇΓöÇ Frontend/                              # Application Web Responsive (React / Vue / Angular)
Γöé
Γö£ΓöÇΓöÇ Documentation/                         # Dossiers techniques, diagrammes & pr├⌐sentations
Γöé   Γö£ΓöÇΓöÇ Dossier_Technique.md               # Document technique global (Rendu Blackboard)
Γöé   Γöé
Γöé   Γö£ΓöÇΓöÇ Diagrams/                          # Diagrammes UML & Architecture (SVG, PDF)
Γöé   Γöé   Γö£ΓöÇΓöÇ architecture_globale.svg       # Diagramme d'architecture globale
Γöé   Γöé   Γö£ΓöÇΓöÇ use_case_global.svg            # Diagramme de cas d'utilisation g├⌐n├⌐ral
Γöé   Γöé   Γö£ΓöÇΓöÇ Diagramme_Cas_Utilisation.pdf  # Fiche explicative du cas d'utilisation
Γöé   Γöé   ΓööΓöÇΓöÇ ...                            # Diagrammes de classes & s├⌐quences par microservice
Γöé   Γöé
Γöé   ΓööΓöÇΓöÇ Presentation/                      # Supports de soutenance orale (S├⌐ance 4)
Γöé
ΓööΓöÇΓöÇ README.md                              # Documentation g├⌐n├⌐rale du d├⌐p├┤t
```

---

## Workflow Git

- **`main`** : Version stable et pr├⌐sentable.
- **`develop`** : Int├⌐gration des fonctionnalit├⌐s valid├⌐es.
- **`feature/<nom>`** : D├⌐veloppement d'une fonctionnalit├⌐ ou d'un microservice.
- **`fix/<nom>`** : Correction cibl├⌐e.
- Chaque contribution passe par une **Pull Request**, une revue de code et des tests avant fusion.

---

## Livrables de la S├⌐ance 4

- **Diagramme d'Architecture Globale :** [`Documentation/Diagrams/architecture_globale.svg`](Documentation/Diagrams/architecture_globale.svg)
- **Dossier Technique Global :** [`Documentation/Dossier_Technique.md`](Documentation/Dossier_Technique.md)
- **Diagramme de Cas d'Utilisation :** [`Documentation/Diagrams/Diagramme_Cas_Utilisation.pdf`](Documentation/Diagrams/Diagramme_Cas_Utilisation.pdf)
