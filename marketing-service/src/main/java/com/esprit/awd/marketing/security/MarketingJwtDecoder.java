package com.esprit.awd.marketing.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

/**
 * JwtDecoder compatible avec Keycloak OIDC (RS256/asymetrique via JWKS/issuer-uri)
 * et, si active, le mode HMAC partage identity-service (sans confusion d'algorithme),
 * avec validation uniforme des claims (expiration, issuer, audience).
 */
public class MarketingJwtDecoder implements JwtDecoder {

    private final JwtDecoder oauth2JwtDecoder;
    private final JwtService hmacJwtService;
    private final boolean hmacFallbackEnabled;
    private final ObjectMapper objectMapper;
    private final OAuth2TokenValidator<Jwt> tokenValidator;

    public MarketingJwtDecoder(JwtDecoder oauth2JwtDecoder,
                               JwtService hmacJwtService,
                               boolean hmacFallbackEnabled,
                               ObjectMapper objectMapper) {
        this(oauth2JwtDecoder, hmacJwtService, hmacFallbackEnabled, objectMapper, null);
    }

    public MarketingJwtDecoder(JwtDecoder oauth2JwtDecoder,
                               JwtService hmacJwtService,
                               boolean hmacFallbackEnabled,
                               ObjectMapper objectMapper,
                               OAuth2TokenValidator<Jwt> tokenValidator) {
        this.oauth2JwtDecoder = oauth2JwtDecoder;
        this.hmacJwtService = hmacJwtService;
        this.hmacFallbackEnabled = hmacFallbackEnabled;
        this.objectMapper = objectMapper;
        this.tokenValidator = tokenValidator;
    }

    @Override
    public Jwt decode(String token) throws JwtException {
        String alg = extractAlgorithm(token);
        if (alg == null || "NONE".equals(alg)) {
            throw new BadJwtException("Algorithme JWT absent ou non autorise");
        }
        Jwt decoded;
        if (alg.startsWith("HS")) {
            if (!hmacFallbackEnabled) {
                throw new BadJwtException("Les jetons HMAC ne sont pas actives : fournisseur OAuth2/Keycloak requis");
            }
            decoded = hmacJwtService.parseAsSpringJwt(token);
        } else {
            if (oauth2JwtDecoder == null) {
                throw new BadJwtException("Aucun fournisseur OAuth2/Keycloak (issuer-uri ou jwk-set-uri) configure pour le jeton " + alg);
            }
            decoded = oauth2JwtDecoder.decode(token);
        }

        if (tokenValidator != null) {
            OAuth2TokenValidatorResult result = tokenValidator.validate(decoded);
            if (result.hasErrors()) {
                throw new JwtValidationException("Validation des claims JWT echouee", result.getErrors());
            }
        }
        return decoded;
    }

    private String extractAlgorithm(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        int firstDot = token.indexOf('.');
        if (firstDot <= 0) {
            return null;
        }
        try {
            byte[] decodedHeader = Base64.getUrlDecoder().decode(token.substring(0, firstDot));
            JsonNode headerNode = objectMapper.readTree(new String(decodedHeader, StandardCharsets.UTF_8));
            JsonNode algNode = headerNode.get("alg");
            return algNode != null && !algNode.asText().isBlank()
                    ? algNode.asText().trim().toUpperCase(Locale.ROOT)
                    : null;
        } catch (Exception ex) {
            throw new BadJwtException("En-tete JWT invalide", ex);
        }
    }
}
