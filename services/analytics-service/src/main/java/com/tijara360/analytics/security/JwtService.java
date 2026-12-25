package com.tijara360.analytics.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Validates HMAC-signed JWT bearer tokens issued by the Auth/Identity Service
 * and extracts the {@code userId} and role claims propagated by the gateway.
 */
@Component
public class JwtService {

    private final SecretKey signingKey;

    public JwtService(
            @Value("${analytics.security.jwt.secret:404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970}")
            String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Parses and verifies a signed JWT.
     *
     * @throws io.jsonwebtoken.JwtException when the signature, structure or
     *                                      expiration is invalid
     */
    public AuthenticatedUser parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Object rawUserId = claims.get("userId");
        if (rawUserId == null) {
            rawUserId = claims.get("uid");
        }
        String userId = rawUserId != null ? String.valueOf(rawUserId) : claims.getSubject();

        return new AuthenticatedUser(userId, extractRoles(claims));
    }

    private List<String> extractRoles(Claims claims) {
        Set<String> roles = new LinkedHashSet<>();
        addRoles(roles, claims.get("roles"));
        addRoles(roles, claims.get("authorities"));
        addRoles(roles, claims.get("role"));
        addRoles(roles, claims.get("scope"));
        if (roles.isEmpty()) {
            roles.add("ROLE_USER");
        }
        return new ArrayList<>(roles);
    }

    private void addRoles(Set<String> target, Object raw) {
        if (raw == null) {
            return;
        }
        if (raw instanceof Collection<?> collection) {
            for (Object item : collection) {
                if (item != null) {
                    target.add(normalizeRole(String.valueOf(item)));
                }
            }
            return;
        }
        String text = String.valueOf(raw);
        for (String part : text.split("[,\\s]+")) {
            if (!part.isBlank()) {
                target.add(normalizeRole(part));
            }
        }
    }

    public static String normalizeRole(String role) {
        String trimmed = role.trim().toUpperCase();
        return trimmed.startsWith("ROLE_") ? trimmed : "ROLE_" + trimmed;
    }

    public record AuthenticatedUser(String userId, List<String> roles) {
    }
}
