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
     * @param gatewayUrl advertised as the OpenAPI {@code servers} entry so the
     *                   aggregated Swagger UI at the Gateway executes every call
     *                   through the edge (SOP: external clients never address
     *                   services directly). Falls back to the local port when
     *                   the property is absent.
     */
    @Bean
    public OpenAPI analyticsServiceOpenApi(
            @Value("${analytics.openapi.server-url:http://localhost:8085}") String gatewayUrl) {
        return new OpenAPI()
                .servers(List.of(new Server()
                        .url(gatewayUrl)
                        .description("Tijara360 API Gateway (edge)")))
                .info(new Info()
                        .title("Tijara360 Analytics Service API")
                        .description("""
                                Autonomous bounded context for business analytics, KPI calculations,
                                metric aggregations and statistical reporting.
                                Exposed through the Spring Cloud API Gateway (http://localhost:8085/swagger-ui.html).
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Tijara360 Engineering Team")
                                .email("engineering@tijara360.com")))
                // Declaring the scheme is what makes Swagger UI render the
                // Authorize button; requests then carry the bearer token.
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .description("Paste the shared dev token: tijara360-dev-token")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
