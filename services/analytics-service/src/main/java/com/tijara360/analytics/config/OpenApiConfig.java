package com.tijara360.analytics.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI analyticsServiceOpenApi() {
        return new OpenAPI()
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
                                .email("engineering@tijara360.com")));
    }
}
