package com.esprit.awd.marketing.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Valide les jetons HMAC Bearer emis par identity-service lorsque le mode de compatibilite HMAC est active.
 * Ne stocke jamais de secret en dur dans le code source.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    @Value("${jwt.secret:}")
    private String configuredSecret;

    @Value("${jwt.require-configured-secret:false}")
    private boolean requireConfiguredSecret;

    @Value("${marketing.security.hmac-fallback-enabled:true}")
    private boolean hmacFallbackEnabled;

    private SecretKey signingKey;

    @PostConstruct
    void initKey() {
        if (configuredSecret != null && !configuredSecret.isBlank()) {
            byte[] keyBytes = configuredSecret.trim().getBytes(StandardCharsets.UTF_8);
            if (keyBytes.length < 32) {
                throw new IllegalStateException("jwt.secret doit faire au moins 32 octets (256 bits) pour HMAC-SHA");
            }
            this.signingKey = Keys.hmacShaKeyFor(keyBytes);
            return;
        }
        if (requireConfiguredSecret && hmacFallbackEnabled) {
            throw new IllegalStateException("JWT_SECRET doit etre configure lorsque jwt.require-configured-secret=true");
        }
        if (hmacFallbackEnabled) {
            byte[] ephemeral = new byte[64];
            new SecureRandom().nextBytes(ephemeral);
            this.signingKey = Keys.hmacShaKeyFor(ephemeral);
            log.warn("JWT_SECRET non configure : cle HMAC ephemere generee pour cette session locale uniquement.");
        }
    }

    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }

    @SuppressWarnings("unchecked")
    public List<String> extractRoles(String token) {
        Object raw = extractAllClaims(token).get("roles");
        if (raw instanceof List<?> list) {
            return list.stream().map(Object::toString).toList();
        }
        return List.of();
    }

    public boolean isTokenValid(String token) {
        if (signingKey == null) {
            return false;
        }
        try {
            Claims claims = extractAllClaims(token);
            Date expiration = claims.getExpiration();
            return claims.getSubject() != null
                    && !claims.getSubject().isBlank()
                    && (expiration == null || expiration.after(new Date()));
        } catch (Exception ex) {
            return false;
        }
    }

    public Jwt parseAsSpringJwt(String token) {
        if (signingKey == null) {
            throw new BadJwtException("Cle HMAC non initialisee");
        }
        try {
            var jws = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token);
            Claims claims = jws.getPayload();
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank()) {
                throw new BadJwtException("Le jeton JWT ne contient pas de sujet (sub)");
            }
            Date expiration = claims.getExpiration();
            if (expiration != null && !expiration.after(new Date())) {
                throw new BadJwtException("Le jeton JWT est expire");
            }

            Map<String, Object> headerMap = new LinkedHashMap<>();
            jws.getHeader().forEach(headerMap::put);
            Map<String, Object> claimMap = new LinkedHashMap<>(claims);

            Instant issuedAt = claims.getIssuedAt() != null ? claims.getIssuedAt().toInstant() : Instant.now();
            Instant expiresAt = expiration != null ? expiration.toInstant() : null;
            return new Jwt(token, issuedAt, expiresAt, headerMap, claimMap);
        } catch (BadJwtException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadJwtException("Jeton JWT HMAC invalide ou expire", ex);
        }
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
