package com.tijara360.analytics.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * Bearer authentication filter supporting both:
 * 1) JWT tokens signed by identity-service (with ROLE_USER, ROLE_SELLER, ROLE_ADMIN)
 * 2) The configured local dev fallback token.
 */
@Component
public class BearerTokenFilter extends OncePerRequestFilter {

    private static final Set<String> VALID_ROLES = Set.of("ROLE_USER", "ROLE_SELLER", "ROLE_ADMIN");

    private final String expectedDevToken;
    private final SecretKey signingKey;

    public BearerTokenFilter(
            @Value("${analytics.security.token:tijara360-dev-token}") String expectedDevToken,
            @Value("${jwt.secret:404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970}") String jwtSecret) {
        this.expectedDevToken = expectedDevToken;
        this.signingKey = Keys.hmacShaKeyFor(jwtSecret.trim().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path.startsWith("/actuator")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.equals("/swagger-ui.html")
                || path.equals("/error");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7).trim();
            if (expectedDevToken.equals(token) || isValidJwt(token, request)) {
                filterChain.doFilter(request, response);
                return;
            }
        }

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(
                "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Missing or invalid bearer token\"}");
    }

    private boolean isValidJwt(String token, HttpServletRequest request) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Date expiration = claims.getExpiration();
            if (claims.getSubject() == null || claims.getSubject().isBlank()) {
                return false;
            }
            if (expiration != null && expiration.before(new Date())) {
                return false;
            }
            Object rawRoles = claims.get("roles");
            if (rawRoles instanceof List<?> roleList && !roleList.isEmpty()) {
                boolean hasKnownRole = roleList.stream()
                        .map(Object::toString)
                        .anyMatch(VALID_ROLES::contains);
                if (!hasKnownRole) {
                    return false;
                }
                request.setAttribute("jwtRoles", roleList);
            }
            request.setAttribute("jwtSubject", claims.getSubject());
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
