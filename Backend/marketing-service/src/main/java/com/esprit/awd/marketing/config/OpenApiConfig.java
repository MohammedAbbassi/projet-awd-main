package com.esprit.awd.marketing.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Marketing Studio Service API - Tijara360",
                version = "1.0.0",
                description = "Microservice de creation et gestion des campagnes marketing, contenus, comptes sociaux, planification et suivi des performances.",
                contact = @Contact(name = "Equipe Tijara360 - Projet AWD ESPRIT")
        ),
        servers = {
                @Server(url = "/", description = "Serveur courant (API Gateway 8080 ou Direct 8088)"),
                @Server(url = "http://localhost:8080", description = "API Gateway (routes /api/marketing/** ou /api/v1/**)"),
                @Server(url = "http://localhost:8088", description = "Marketing Service Direct")
        },
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token JWT Bearer (Keycloak OAuth2 / OIDC ou identity-service)"
)
public class OpenApiConfig {
}
