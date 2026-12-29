package com.startup.builder.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI / Swagger UI configuration.
 * Defaults match the 4SSA10 architecture: API Gateway on :5000, service on :8081.
 * Includes Bearer JWT scheme so Swagger UI "Try it out" works with Keycloak tokens.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI startupBuilderOpenApi(
            @Value("${server.port:8081}") String port,
            @Value("${app.gateway.url:http://localhost:5000}") String gatewayUrl) {
        return new OpenAPI()
                .info(new Info()
                        .title("Startup Builder Service API")
                        .version("1.0.0")
                        .description("RESTful API for managing startup projects, business ideas, " +
                                "business plans, project goals, and project tasks.")
                        .contact(new Contact().name("Startup Builder Team")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .name(BEARER_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Keycloak RS256 access token from realm startup-builder")))
                .servers(List.of(
                        new Server().url("/").description("Current host (Gateway or Direct)"),
                        new Server().url(gatewayUrl).description("API Gateway"),
                        new Server().url("http://localhost:" + port).description("Direct service")));
    }
}
