package com.tijara360.store.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String extractUserId(String token) {
        Claims claims = extractAllClaims(token);
        Object rawUserId = claims.get("userId");
        if (rawUserId == null) {
            rawUserId = claims.get("uid");
        }
        return rawUserId != null ? String.valueOf(rawUserId) : claims.getSubject();
    }

    public List<String> extractRoles(String token) {
        Claims claims = extractAllClaims(token);
        Set<String> roles = new LinkedHashSet<>();
        collectRoles(roles, claims.get("roles"));
        collectRoles(roles, claims.get("authorities"));
        collectRoles(roles, claims.get("role"));
        collectRoles(roles, claims.get("scope"));
        if (roles.isEmpty()) {
            roles.add("ROLE_USER");
        }
        return List.copyOf(roles);
    }

    public boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    public boolean isRefreshToken(String token) {
        return "refresh".equals(extractAllClaims(token).get("type", String.class));
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        return claimsResolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private void collectRoles(Set<String> target, Object raw) {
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
        for (String part : String.valueOf(raw).split("[,\\s]+")) {
            if (!part.isBlank()) {
                target.add(normalizeRole(part));
            }
        }
    }

    private String normalizeRole(String role) {
        String trimmed = role.trim().toUpperCase();
        return trimmed.startsWith("ROLE_") ? trimmed : "ROLE_" + trimmed;
    }
}