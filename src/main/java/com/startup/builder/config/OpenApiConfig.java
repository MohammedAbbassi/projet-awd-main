package com.startup.builder.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI / Swagger UI configuration.
 * Sets the correct server URL so Swagger UI "Try it out" posts to the right host.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI startupBuilderOpenApi(@Value("${server.port:8085}") String port) {
        return new OpenAPI()
                .info(new Info()
                        .title("Startup Builder Service API")
                        .version("1.0.0")
                        .description("RESTful API for managing startup projects, business ideas, " +
                                "business plans, project goals, and project tasks.")
                        .contact(new Contact().name("Startup Builder Team")))
                .servers(List.of(
                        new Server().url("/").description("Current host (Gateway or Direct)"),
                        new Server().url("http://localhost:8080").description("API Gateway"),
                        new Server().url("http://localhost:" + port).description("Direct service")));
    }
}
