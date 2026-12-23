package com.esprit.awd.marketing;

import com.esprit.awd.marketing.security.JwtService;
import com.esprit.awd.marketing.security.MarketingJwtDecoder;
import com.esprit.awd.marketing.security.SecurityConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:keycloaksectestdb;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "eureka.client.enabled=false",
        "marketing.seed.enabled=false",
        "marketing.scheduler.enabled=false",
        "marketing.events.rabbitmq-enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "management.health.rabbit.enabled=false",
        "marketing.security.keycloak.client-id=marketing-web",
        "marketing.security.expected-issuer=https://auth.tijara360.tn/realms/tijara360",
        "marketing.security.expected-audience=marketing-service,account",
        "marketing.security.hmac-fallback-enabled=true",
        "jwt.secret=test-only-hmac-sha256-secret-key-for-keycloak-dual-mode-tests-2026",
        "jwt.require-configured-secret=true"
})
class KeycloakSecurityIntegrationTest {

    private static final String EXPECTED_ISSUER = "https://auth.tijara360.tn/realms/tijara360";
    private static final KeyPair RSA_KEY_PAIR = generateRsaKeyPair();

    private static KeyPair generateRsaKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @TestConfiguration
    static class KeycloakTestDecoderConfig {
        @Bean
        @Primary
        JwtDecoder testDualJwtDecoder(SecurityConfig securityConfig,
                                      JwtService jwtService,
                                      ObjectMapper objectMapper) {
            OAuth2TokenValidator<Jwt> validator = securityConfig.buildJwtValidator();
            NimbusJwtDecoder keycloakRsaDecoder = NimbusJwtDecoder
                    .withPublicKey((RSAPublicKey) RSA_KEY_PAIR.getPublic())
                    .build();
            keycloakRsaDecoder.setJwtValidator(validator);
            return new MarketingJwtDecoder(keycloakRsaDecoder, jwtService, true, objectMapper, validator);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SecurityConfig securityConfig;

    @Autowired
    private JwtService jwtService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private String signKeycloakRs256Token(String username, String email, List<String> realmRoles, List<String> clientRoles) throws Exception {
        return signKeycloakRs256Token(username, email, true, EXPECTED_ISSUER, List.of("marketing-service"), realmRoles, clientRoles);
    }

    private String signKeycloakRs256Token(String username,
                                          String email,
                                          Boolean emailVerified,
                                          String issuer,
                                          List<String> audiences,
                                          List<String> realmRoles,
                                          List<String> clientRoles) throws Exception {
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .subject("kc-sub-" + username)
                .issuer(issuer)
                .audience(audiences)
                .claim("preferred_username", username)
                .claim("email", email)
                .claim("realm_access", Map.of("roles", realmRoles))
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(Instant.now().plusSeconds(3600)));
        if (emailVerified != null) {
            claims.claim("email_verified", emailVerified);
        }
        if (clientRoles != null) {
            claims.claim("resource_access", Map.of("marketing-web", Map.of("roles", clientRoles)));
        }
        SignedJWT signed = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).build(),
                claims.build()
        );
        signed.sign(new RSASSASigner((RSAPrivateKey) RSA_KEY_PAIR.getPrivate()));
        return signed.serialize();
    }

    @Test
    void keycloakRs256TokenSupportsGatewayRouteCorrelationIdSortValidationAndRbac() throws Exception {
        String sellerToken = signKeycloakRs256Token("med", "kc.seller@tijara360.tn", List.of("seller"), null);
        String adminToken = signKeycloakRs256Token("root", "kc.admin@tijara360.tn", List.of("offline_access"), List.of("ADMIN"));
        String guestToken = signKeycloakRs256Token("guest", "guest@tijara360.tn", List.of("guest"), null);

        // Unauthorized role rejected with 403 Forbidden
        mockMvc.perform(get("/api/marketing/campaigns")
                        .header("Authorization", "Bearer " + guestToken))
                .andExpect(status().isForbidden());

        // Seller cannot read /actuator/metrics (ADMIN only)
        mockMvc.perform(get("/actuator/metrics")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isForbidden());

        // Admin can read /actuator/metrics
        mockMvc.perform(get("/actuator/metrics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Create & list via Gateway prefix /api/marketing/campaigns + Correlation ID propagation
        MvcResult createRes = mockMvc.perform(post("/api/marketing/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .header("X-Correlation-Id", "corr-test-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Keycloak Campaign", "channel": "INSTAGRAM", "goal": "OIDC Test"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Correlation-Id", "corr-test-123"))
                .andExpect(jsonPath("$.ownerEmail").value("kc.seller@tijara360.tn"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long campaignId = created.get("id").asLong();

        // Invalid sortBy cleanly returns 400 Bad Request (never 500)
        mockMvc.perform(get("/api/marketing/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .param("sortBy", "nonExistentField"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Partial content creation + PATCH /contents/{id} + cleanup
        MvcResult contentRes = mockMvc.perform(post("/api/marketing/campaigns/" + campaignId + "/contents")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Banniere", "description": "Initiale", "contentType": "IMAGE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long contentId = objectMapper.readTree(contentRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/marketing/contents/" + contentId)
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Description mise a jour"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Banniere"))
                .andExpect(jsonPath("$.description").value("Description mise a jour"));

        mockMvc.perform(delete("/api/marketing/contents/" + contentId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/marketing/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void rejectsWrongIssuerWrongAudienceAlgNoneUnverifiedEmailSpoofingAndDisabledHmacFallback() throws Exception {
        String wrongIssuerToken = signKeycloakRs256Token(
                "med", "kc.seller@tijara360.tn", true,
                "https://evil-idp.example/realms/fake", List.of("marketing-service"),
                List.of("seller"), null
        );
        mockMvc.perform(get("/api/marketing/campaigns")
                        .header("Authorization", "Bearer " + wrongIssuerToken))
                .andExpect(status().isUnauthorized());

        String wrongAudienceToken = signKeycloakRs256Token(
                "med", "kc.seller@tijara360.tn", true,
                EXPECTED_ISSUER, List.of("other-microservice"),
                List.of("seller"), null
        );
        mockMvc.perform(get("/api/marketing/campaigns")
                        .header("Authorization", "Bearer " + wrongAudienceToken))
                .andExpect(status().isUnauthorized());

        PlainJWT algNoneJwt = new PlainJWT(new JWTClaimsSet.Builder()
                .subject("med")
                .issuer(EXPECTED_ISSUER)
                .audience("marketing-service")
                .claim("realm_access", Map.of("roles", List.of("admin")))
                .expirationTime(Date.from(Instant.now().plusSeconds(3600)))
                .build());
        mockMvc.perform(get("/api/marketing/campaigns")
                        .header("Authorization", "Bearer " + algNoneJwt.serialize()))
                .andExpect(status().isUnauthorized());

        // Unverified email claim must be ignored so attacker cannot spoof victim@tijara360.tn
        String unverifiedEmailToken = signKeycloakRs256Token(
                "safe.user", "victim@tijara360.tn", false,
                EXPECTED_ISSUER, List.of("marketing-service"),
                List.of("seller"), null
        );
        mockMvc.perform(post("/api/marketing/campaigns")
                        .header("Authorization", "Bearer " + unverifiedEmailToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Verified Check", "channel": "INSTAGRAM"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerEmail").value("safe.user"));

        // Direct decoder checks: HMAC HS256 rejected when hmacFallbackEnabled=false + claim validator applied uniformly to HMAC
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String hmacBadAudience = Jwts.builder()
                .subject("hmac@tijara360.tn")
                .issuer(EXPECTED_ISSUER)
                .claim("aud", List.of("wrong-service"))
                .claim("roles", List.of("ROLE_SELLER"))
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();
        MarketingJwtDecoder strictHmacOffDecoder = new MarketingJwtDecoder(
                null, jwtService, false, objectMapper, securityConfig.buildJwtValidator());
        assertThrows(BadJwtException.class, () -> strictHmacOffDecoder.decode(hmacBadAudience));

        MarketingJwtDecoder strictHmacOnDecoder = new MarketingJwtDecoder(
                null, jwtService, true, objectMapper, securityConfig.buildJwtValidator());
        assertThrows(JwtValidationException.class, () -> strictHmacOnDecoder.decode(hmacBadAudience));

        // Fail-fast check when neither OAuth2 nor HMAC fallback is configured
        SecurityConfig misconfigured = new SecurityConfig(objectMapper, null);
        ReflectionTestUtils.setField(misconfigured, "hmacFallbackEnabled", false);
        assertThrows(IllegalStateException.class, () -> misconfigured.jwtDecoder(jwtService));
    }

    @Test
    void actuatorHealthRedactsDetailsForAnonymousAndSellerAndRevealsToAdmin() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());

        String sellerToken = signKeycloakRs256Token("med", "kc.seller@tijara360.tn", List.of("seller"), null);
        mockMvc.perform(get("/actuator/health")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        String adminToken = signKeycloakRs256Token("root", "kc.admin@tijara360.tn", List.of("admin"), null);
        mockMvc.perform(get("/actuator/health")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").exists());
    }
}
