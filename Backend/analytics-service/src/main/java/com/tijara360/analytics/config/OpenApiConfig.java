package com.tijara360.analytics.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI analyticsServiceOpenApi() {
        final String schemeName = "bearerAuth";
        return new OpenAPI()
                .servers(List.of(
                        new Server().url("/").description("API Gateway (8085) or Current Server"),
                        new Server().url("http://localhost:8089").description("Analytics Service Direct")))
                .info(new Info()
                        .title("Tijara360 Analytics Service API")
                        .description("""
                                Autonomous bounded context for business analytics, KPI calculations,
                                metric aggregations and statistical reporting.
                                Accepts JWT Bearer tokens issued by identity-service (ROLE_USER, ROLE_SELLER, ROLE_ADMIN).
                                Exposed through the Spring Cloud API Gateway (http://localhost:8085/swagger-ui.html).
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Tijara360 Engineering Team")
                                .email("engineering@tijara360.com")))
                .addSecurityItem(new SecurityRequirement().addList(schemeName))
                .components(new Components()
                        .addSecuritySchemes(schemeName,
                                new SecurityScheme()
                                        .name(schemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }
}
