package com.esprit.awd.marketing.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Date;
import java.util.List;

/**
 * Valide et extrait les claims des JWT Bearer emis par identity-service.
 * Ne stocke jamais de secret en dur dans le code source.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    @Value("${jwt.secret:}")
    private String configuredSecret;

    @Value("${jwt.require-configured-secret:false}")
    private boolean requireConfiguredSecret;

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
        if (requireConfiguredSecret) {
            throw new IllegalStateException("JWT_SECRET doit etre configure lorsque jwt.require-configured-secret=true");
        }
        byte[] ephemeral = new byte[64];
        new SecureRandom().nextBytes(ephemeral);
        this.signingKey = Keys.hmacShaKeyFor(ephemeral);
        log.warn("JWT_SECRET non configure : cle HMAC ephemere generee pour cette session locale uniquement.");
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
        return List.of("ROLE_SELLER");
    }

    public boolean isTokenValid(String token) {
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

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
