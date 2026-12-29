package com.esprit.awd.marketing.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Marketing Studio Service API - Tijara360",
                version = "1.0.0",
                description = "Microservice de creation et gestion des campagnes marketing, contenus, comptes sociaux, planification et suivi des performances.",
                contact = @Contact(name = "Equipe Tijara360 - Projet AWD ESPRIT")
        ),
        servers = {
                @Server(url = "/", description = "Serveur courant (API Gateway 8085 ou Direct 8088)"),
                @Server(url = "http://localhost:8085", description = "API Gateway"),
                @Server(url = "http://localhost:8088", description = "Marketing Service Direct")
        },
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token JWT Bearer obtenu aupres de identity-service"
)
public class OpenApiConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}
