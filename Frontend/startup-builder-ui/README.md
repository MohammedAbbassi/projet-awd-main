# Startup Builder — Frontend autonome

Cette application Next.js est le frontend indépendant du microservice Startup Builder.

## Architecture indépendante

- Frontend : `Frontend/startup-builder-ui`, port 3001.
- Backend : `Backend/startup-service`, Spring Boot, Eureka ID `startup-service`, port 8082.
- Base dédiée : MySQL `startup_builder_db`, utilisateur `startup_app`, volume Docker `startup-db-data`.
- Entrée API : API Gateway `http://localhost:8080`, préfixe `/api/**`.
- Événements : RabbitMQ `startup.domain.events`, consommés par Analytics.

Le frontend ne lit et n'écrit jamais dans la base MySQL. Il appelle uniquement l'API REST à travers le Gateway. Les données Startup Builder restent dans la base possédée par le service.

## Lancement local

Depuis la racine du dépôt :

```powershell
cd Frontend/startup-builder-ui
npm ci
npm run dev
```

Ouvrir `http://localhost:3001`. Après une compilation de production, `npm start` lance le serveur standalone sur le même port.

Créer `.env.local` à partir de `.env.example` si le Gateway n'est pas à `http://localhost:8080`.

## Connexion

Le frontend autonome accepte un access token JWT émis par le realm Keycloak `tijara360`, puis l'envoie au Gateway dans `Authorization: Bearer`. Le jeton doit être obtenu via le client OIDC public `tijara360-web` (Authorization Code + PKCE) et collé dans l'écran. Cette interface utilise actuellement la saisie du jeton ; le parcours OIDC intégré au frontend reste à développer. Le jeton est conservé uniquement dans le stockage local de ce navigateur.

## Déploiement Docker Compose

Depuis la racine :

```powershell
docker compose up -d --build startup-db startup-service api-gateway startup-builder-frontend
```

UI : `http://localhost:3001`

API Gateway : `http://localhost:8080`

Eureka : `http://localhost:8761`

Swagger global : `http://localhost:8080/swagger-ui.html`

La base `startup_builder_db` est séparée de `analytics_db`. Ne pas exécuter `docker compose down -v` sauf si la suppression des volumes persistants est volontaire.
