package com.tijara360.analytics.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Populates {@link SecurityContextHolder} from either:
 * <ol>
 *   <li>the {@code Authorization: Bearer <jwt>} header (signature verified locally), or</li>
 *   <li>the {@code X-User-Id} / {@code X-User-Roles} headers propagated by the
 *       API Gateway after it validated the JWT (SOP-105).</li>
 * </ol>
 * Requests carrying neither remain anonymous and are rejected with 401 by the
 * Spring Security entry point.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            JwtService.AuthenticatedUser user = resolveUser(request);
            if (user != null) {
                List<SimpleGrantedAuthority> authorities = user.roles().stream()
                        .map(SimpleGrantedAuthority::new)
                        .toList();
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(user.userId(), null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
    }

    private JwtService.AuthenticatedUser resolveUser(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                return jwtService.parse(authorization.substring(7).trim());
            } catch (Exception ignored) {
                // Invalid bearer token: do not fall back to spoofable headers.
                return null;
            }
        }

        String gatewayUserId = request.getHeader("X-User-Id");
        String gatewayRoles = request.getHeader("X-User-Roles");
        if (gatewayUserId != null && !gatewayUserId.isBlank()) {
            List<String> roles = gatewayRoles == null || gatewayRoles.isBlank()
                    ? List.of("ROLE_USER")
                    : Arrays.stream(gatewayRoles.split(","))
                    .map(String::trim)
                    .filter(role -> !role.isEmpty())
                    .map(JwtService::normalizeRole)
                    .distinct()
                    .toList();
            return new JwtService.AuthenticatedUser(gatewayUserId.trim(), roles);
        }
        return null;
    }
}
