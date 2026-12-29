package com.startup.builder.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Startup Builder validates Keycloak-issued bearer tokens.
 * APP_SECURITY_ENABLED=false is rejected at startup; there is no permissive fallback.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        if (!securityEnabled) {
            throw new IllegalStateException(
                    "Startup Builder security cannot be disabled. Set APP_SECURITY_ENABLED=true.");
        }

        http.cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/actuator/health", "/actuator/health/**",
                            "/actuator/info",
                            "/swagger-ui.html", "/swagger-ui/**",
                            "/v3/api-docs", "/v3/api-docs/**").permitAll()
                    .requestMatchers("/actuator/loggers/**", "/actuator/metrics/**").hasAnyRole("ADMIN", "USER", "SELLER")
                    .requestMatchers("/api/**").hasAnyRole("USER", "SELLER", "ADMIN")
                    .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(
                    jwt -> jwt.jwtAuthenticationConverter(keycloakJwtAuthenticationConverter())));
        return http.build();
    }

    @Bean
    Converter<Jwt, AbstractAuthenticationToken> keycloakJwtAuthenticationConverter() {
        return new Converter<Jwt, AbstractAuthenticationToken>() {
            @Override
            public AbstractAuthenticationToken convert(Jwt jwt) {
                Collection<GrantedAuthority> authorities = new ArrayList<>();
                addRoles(authorities, jwt.getClaims().get("roles"));
                addRoles(authorities, jwt.getClaims().get("authorities"));

                Object realmAccessClaim = jwt.getClaims().get("realm_access");
                if (realmAccessClaim instanceof Map<?, ?> realmAccess) {
                    addRoles(authorities, realmAccess.get("roles"));
                }

                Object resourceAccessClaim = jwt.getClaims().get("resource_access");
                if (resourceAccessClaim instanceof Map<?, ?> resourceAccess) {
                    resourceAccess.values().stream()
                            .filter(Map.class::isInstance)
                            .map(Map.class::cast)
                            .map(client -> client.get("roles"))
                            .forEach(roles -> addRoles(authorities, roles));
                }

                Object rawUserId = jwt.getClaims().get("userId");
                if (rawUserId == null) {
                    rawUserId = jwt.getClaims().get("uid");
                }
                String userId = rawUserId != null ? String.valueOf(rawUserId) : jwt.getSubject();
                return new JwtAuthenticationToken(jwt, authorities, userId);
            }
        };
    }

    private void addRoles(Collection<GrantedAuthority> authorities, Object rawRoles) {
        if (rawRoles instanceof Collection<?> roles) {
            roles.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .map(role -> role.trim().toUpperCase())
                    .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                    .map(SimpleGrantedAuthority::new)
                    .forEach(authorities::add);
        }
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin"));
        config.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
