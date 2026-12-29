package com.tijara360.store.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    public OpenAPI storeOpenAPI() {
        OpenAPI openAPI = new OpenAPI()
                .servers(List.of(new Server().url("/").description("Current Server")))
                .info(new Info()
                        .title("Tijara360 — Store Manager Service API")
                        .version("1.0.0")
                        .description("Microservice de gestion des boutiques, catégories et produits"));

        if (securityEnabled) {
            final String securitySchemeName = "bearerAuth";
            openAPI.addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                    .components(new Components()
                            .addSecuritySchemes(securitySchemeName,
                                    new SecurityScheme()
                                            .name(securitySchemeName)
                                            .type(SecurityScheme.Type.HTTP)
                                            .scheme("bearer")
                                            .bearerFormat("JWT")));
        }

        return openAPI;
    }
}