package com.esprit.awd.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Edge JWT validation (SOP-105): intercepts protected business routes,
 * verifies the {@code Authorization: Bearer <jwt>} signature, extracts the
 * {@code userId} and roles claims and propagates them downstream as
 * {@code X-User-Id}, {@code X-User-Roles} and the original Authorization
 * header. Invalid or missing tokens yield an RFC 9457 401 response.
 *
 * <p>Public routes stay reachable without a token: authentication
 * (login/register/refresh), OpenAPI/Swagger UI, actuator probes, circuit
 * breaker fallbacks and CORS preflight requests.</p>
 */
@Component
public class JwtAuthenticationGatewayFilter implements GlobalFilter, Ordered {

    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/api/v1/auth/",
            "/v3/api-docs",
            "/swagger-ui",
            "/webjars/",
            "/actuator/",
            "/fallback/",
            "/error"
    );

    private final SecretKey signingKey;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationGatewayFilter(
            @Value("${gateway.security.jwt.secret:404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970}")
            String secret,
            ObjectMapper objectMapper) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (request.getMethod() == HttpMethod.OPTIONS || isPublic(path)) {
            return chain.filter(exchange);
        }

        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return unauthorized(exchange, "Missing JWT bearer token");
        }

        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(authorization.substring(7).trim())
                    .getPayload();
        } catch (Exception e) {
            return unauthorized(exchange, "Invalid or expired JWT bearer token");
        }

        if ("refresh".equals(claims.get("type", String.class))) {
            return unauthorized(exchange, "Refresh tokens cannot access protected routes");
        }

        Object rawUserId = claims.get("userId");
        if (rawUserId == null) {
            rawUserId = claims.get("uid");
        }
        String userId = rawUserId != null ? String.valueOf(rawUserId) : claims.getSubject();
        String roles = extractRoles(claims);

        ServerHttpRequest mutated = request.mutate()
                .headers(headers -> {
                    if (userId != null) {
                        headers.set("X-User-Id", userId);
                    }
                    headers.set("X-User-Roles", roles);
                })
                .build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private boolean isPublic(String path) {
        if (path.equals("/swagger-ui.html") || path.equals("/v3/api-docs")) {
            return true;
        }
        return PUBLIC_PREFIXES.stream().anyMatch(path::startsWith);
    }

    private String extractRoles(Claims claims) {
        Set<String> roles = new LinkedHashSet<>();
        collectRoles(roles, claims.get("roles"));
        collectRoles(roles, claims.get("authorities"));
        collectRoles(roles, claims.get("role"));
        collectRoles(roles, claims.get("scope"));
        if (roles.isEmpty()) {
            roles.add("ROLE_USER");
        }
        return String.join(",", roles);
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

    private Mono<Void> unauthorized(ServerWebExchange exchange, String detail) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "https://tijara360.com/problems/401");
        body.put("title", "Unauthorized");
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("detail", detail);
        body.put("instance", exchange.getRequest().getURI().getPath());
        body.put("timestamp", Instant.now().toString());

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        } catch (Exception e) {
            return response.setComplete();
        }
    }

    @Override
    public int getOrder() {
        // Run before routing/load-balancer filters.
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }
}
