package com.esprit.awd.gateway.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Page d'accueil et d'information de l'API Gateway (http://localhost:8085/).
 */
@RestController
public class GatewayHomeController {

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public Mono<String> home() {
        return Mono.just("""
                <!DOCTYPE html>
                <html lang="fr">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>Tijara360 — API Gateway</title>
                  <style>
                    body { font-family: system-ui, -apple-system, sans-serif; background: #0f172a; color: #e2e8f0; margin: 0; padding: 32px; }
                    .container { max-width: 900px; margin: 0 auto; }
                    h1 { color: #38bdf8; margin-bottom: 8px; }
                    p { color: #94a3b8; margin-top: 0; }
                    .links { display: flex; flex-wrap: wrap; gap: 12px; margin: 24px 0; }
                    a.btn { background: #1e293b; color: #38bdf8; border: 1px solid #334155; padding: 10px 16px; border-radius: 8px; text-decoration: none; font-weight: 600; }
                    a.btn:hover { background: #334155; }
                    table { width: 100%; border-collapse: collapse; background: #1e293b; border-radius: 10px; overflow: hidden; }
                    th, td { text-align: left; padding: 12px 16px; border-bottom: 1px solid #334155; }
                    th { background: #0b1220; color: #38bdf8; }
                    code { color: #a5f3fc; }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <h1>Tijara360 / MarketLab — API Gateway (Port 8085)</h1>
                    <p>Point d'entree unique avec routage Eureka, Resilience4j Circuit Breaker et tracabilite X-Correlation-Id.</p>
                    <div class="links">
                      <a class="btn" href="/swagger-ui.html">Swagger UI (Gateway)</a>
                      <a class="btn" href="/actuator/health">Actuator Health</a>
                      <a class="btn" href="/actuator/gateway/routes">Routes Gateway (JSON)</a>
                      <a class="btn" href="http://localhost:8761" target="_blank">Eureka Dashboard (8761)</a>
                      <a class="btn" href="http://localhost:8084/h2-console" target="_blank">H2 Console (8084)</a>
                    </div>
                    <table>
                      <thead>
                        <tr><th>Microservice</th><th>Prefixes routes</th><th>Fallback</th></tr>
                      </thead>
                      <tbody>
                        <tr><td>Identity &amp; Access</td><td><code>/api/v1/auth/**, /api/v1/users/**</code></td><td><code>/fallback/identity</code></td></tr>
                        <tr><td>Startup Builder</td><td><code>/api/v1/projects/**, /api/v1/milestones/**</code></td><td><code>/fallback/startup</code></td></tr>
                        <tr><td>Brand Studio</td><td><code>/api/v1/brands/**</code></td><td><code>/fallback/brand</code></td></tr>
                        <tr><td>Store Manager</td><td><code>/api/v1/stores/**, /api/v1/products/**, /api/v1/categories/**</code></td><td><code>/fallback/store</code></td></tr>
                        <tr><td>Order &amp; Inventory</td><td><code>/api/v1/orders/**, /api/v1/stock/**, /api/v1/inventory/**, /api/v1/deliveries/**, /api/v1/movements/**</code></td><td><code>/fallback/order-inventory</code></td></tr>
                        <tr><td>Marketing Studio</td><td><code>/api/v1/campaigns/**, /api/v1/posts/**</code></td><td><code>/fallback/marketing</code></td></tr>
                        <tr><td>Analytics</td><td><code>/api/v1/analytics/**, /api/v1/reports/**</code></td><td><code>/fallback/analytics</code></td></tr>
                        <tr><td>AI Assistant</td><td><code>/api/v1/conversations/**, /api/v1/assistant/**</code></td><td><code>/fallback/ai-assistant</code></td></tr>
                      </tbody>
                    </table>
                  </div>
                </body>
                </html>
                """);
    }

    @GetMapping(value = "/gateway/info", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<Map<String, Object>> info() {
        return Mono.just(Map.of(
                "service", "api-gateway",
                "port", 8085,
                "swaggerUrl", "/swagger-ui.html",
                "routesUrl", "/actuator/gateway/routes",
                "services", List.of(
                        "identity-service",
                        "startup-service",
                        "brand-service",
                        "store-service",
                        "order-inventory-service",
                        "marketing-service",
                        "analytics-service",
                        "ai-assistant-service"
                )
        ));
    }
}
