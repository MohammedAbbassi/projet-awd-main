package com.tijara360.analytics.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakJwtAuthenticationConverterTest {

    private final KeycloakJwtAuthenticationConverter converter =
            new KeycloakJwtAuthenticationConverter();

    @Test
    void mapsKeycloakRealmRolesAndStableUserId() {
        Jwt jwt = Jwt.withTokenValue("unit-test-only")
                .header("alg", "RS256")
                .subject("subject-123")
                .claim("userId", 42L)
                .claim("realm_access", Map.of("roles", List.of("USER", "SELLER")))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(authentication.getName()).isEqualTo("42");
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .contains("ROLE_USER", "ROLE_SELLER");
    }

    @Test
    void fallsBackToSubjectWhenNoApplicationUserIdClaimExists() {
        Jwt jwt = Jwt.withTokenValue("unit-test-only")
                .header("alg", "RS256")
                .subject("keycloak-subject")
                .claim("realm_access", Map.of("roles", List.of("ADMIN")))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(authentication.getName()).isEqualTo("keycloak-subject");
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .contains("ROLE_ADMIN");
    }
}
