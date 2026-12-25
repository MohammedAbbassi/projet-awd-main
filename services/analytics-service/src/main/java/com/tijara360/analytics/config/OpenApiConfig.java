package com.tijara360.analytics.config;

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

@Configuration
public class OpenApiConfig {

    /**
     * The API Gateway is advertised as the OpenAPI {@code servers} entry so the
     * aggregated Swagger UI executes every call through the single edge entry
     * point (SOP-106 Step 5). Falls back to the local Gateway port.
     */
    @Bean
    public OpenAPI analyticsServiceOpenApi(
            @Value("${analytics.openapi.server-url:http://localhost:8080}") String gatewayUrl) {
        return new OpenAPI()
                .servers(List.of(new Server()
                        .url(gatewayUrl)
                        .description("Tijara360 API Gateway (edge)")))
                .info(new Info()
                        .title("Tijara360 Analytics Service API")
                        .description("""
                                Autonomous bounded context for business analytics, KPI calculations,
                                metric aggregations and statistical reporting.
                                Exposed through the Spring Cloud API Gateway (http://localhost:8080/swagger-ui.html).
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Tijara360 Engineering Team")
                                .email("engineering@tijara360.com")))
                // Declaring the scheme renders the Authorize button; paste the JWT
                // bearer token issued by the Auth/Identity Service.
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT bearer token issued by the Auth/Identity Service")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
