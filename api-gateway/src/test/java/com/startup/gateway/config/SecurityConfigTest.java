package com.startup.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@WebFluxTest
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private ReactiveJwtDecoder reactiveJwtDecoder;

    @Test
    void protectedApiWithoutTokenReturns401() {
        webTestClient.get()
                .uri("/api/projects")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void fallbackEndpointIsPublic() {
        webTestClient.get()
                .uri("/fallback/startup-builder")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(401));
    }

    @Test
    void optionsPreflightIsPublic() {
        webTestClient.options()
                .uri("/api/projects")
                .header("Origin", "http://localhost:3001")
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(401));
    }
}
