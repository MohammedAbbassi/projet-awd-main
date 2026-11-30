package com.esprit.awd.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@TestPropertySource(properties = {
        "eureka.client.enabled=false"
})
class ApiGatewayApplicationTests {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void fallbackEndpointReturns503AndCorrelationId() {
        webTestClient.get()
                .uri("/fallback/order-inventory")
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectHeader().exists("X-Correlation-Id")
                .expectBody()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.service").isEqualTo("order-inventory")
                .jsonPath("$.degraded").isEqualTo(true);
    }

    @Test
    void homePageReturns200WithGatewayPortal() {
        webTestClient.get()
                .uri("/")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Correlation-Id");
    }

    @Test
    void routeLocatorLoadsAllMicroserviceRoutes() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(Route::getId)
                .collectList()
                .block();

        assertThat(routeIds).contains(
                "IDENTITY-SERVICE",
                "STARTUP-SERVICE",
                "BRAND-SERVICE",
                "STORE-SERVICE",
                "ORDER-INVENTORY-SERVICE",
                "MARKETING-SERVICE",
                "ANALYTICS-SERVICE",
                "AI-ASSISTANT-SERVICE"
        );
    }
}
