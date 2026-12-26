package com.esprit.awd.orderinventory.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String extractEmail(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    @SuppressWarnings("unchecked")
    public List<String> extractRoles(String token) {
        Claims claims = extractAllClaims(token);
        Object rawRoles = claims.get("roles");
        if (rawRoles instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }

    public Long extractUserId(String token) {
        Claims claims = extractAllClaims(token);
        Object rawId = claims.get("userId");
        if (rawId instanceof Number num) {
            return num.longValue();
        }
        if (rawId instanceof String str && !str.isBlank()) {
            return Long.parseLong(str);
        }
        return null;
    }

    public Set<Long> extractStoreIds(String token) {
        Claims claims = extractAllClaims(token);
        Object rawStores = claims.get("storeIds");
        if (rawStores instanceof Collection<?> col) {
            Set<Long> storeIds = new HashSet<>();
            for (Object item : col) {
                if (item instanceof Number num) {
                    storeIds.add(num.longValue());
                } else if (item != null) {
                    storeIds.add(Long.parseLong(item.toString()));
                }
            }
            return storeIds;
        }
        return Set.of();
    }

    public boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
