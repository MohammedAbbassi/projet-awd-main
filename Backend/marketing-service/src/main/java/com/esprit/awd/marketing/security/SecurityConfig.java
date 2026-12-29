package com.esprit.awd.marketing.security;

import com.esprit.awd.marketing.exception.ApiErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.*;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final ObjectMapper objectMapper;
    private final KeycloakJwtAuthenticationConverter jwtAuthenticationConverter;

    @Value("${marketing.cors.enabled:true}")
    private boolean corsEnabled;

    @Value("${marketing.cors.allowed-origins:http://localhost:5173,http://localhost:3000,http://localhost:8080,http://localhost:8088}")
    private String allowedOrigins;

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}")
    private String issuerUri;

    @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:}")
    private String jwkSetUri;

    @Value("${marketing.security.expected-issuer:${spring.security.oauth2.resourceserver.jwt.issuer-uri:}}")
    private String expectedIssuer;

    @Value("${marketing.security.expected-audience:}")
    private String expectedAudience;

    @Value("${marketing.security.hmac-fallback-enabled:true}")
    private boolean hmacFallbackEnabled;

    @Value("${spring.h2.console.enabled:false}")
    private boolean h2ConsoleEnabled;

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    public SecurityConfig(ObjectMapper objectMapper,
                          KeycloakJwtAuthenticationConverter jwtAuthenticationConverter) {
        this.objectMapper = objectMapper;
        this.jwtAuthenticationConverter = jwtAuthenticationConverter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtDecoder jwtDecoder,
                                                   BearerTokenResolver bearerTokenResolver) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> {
                    if (corsEnabled) {
                        cors.configurationSource(corsConfigurationSource());
                    } else {
                        cors.disable();
                    }
                })
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            objectMapper.writeValue(response.getOutputStream(),
                                    new ApiErrorResponse(401, "Unauthorized", "Authentification JWT/OAuth2 requise", request.getRequestURI()));
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            objectMapper.writeValue(response.getOutputStream(),
                                    new ApiErrorResponse(403, "Forbidden", "Acces refuse : droits insuffisants", request.getRequestURI()));
                        })
                )
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(
                            "/actuator/health",
                            "/actuator/health/**",
                            "/actuator/info",
                            "/v3/api-docs/**",
                            "/swagger-ui.html",
                            "/swagger-ui/**"
                    ).permitAll();
                    if (h2ConsoleEnabled) {
                        auth.requestMatchers("/h2-console/**").permitAll();
                    }
                    if (securityEnabled) {
                        auth.requestMatchers("/actuator/metrics/**", "/actuator/circuitbreakers/**").hasRole("ADMIN")
                                .requestMatchers("/api/v1/**", "/api/marketing/**").hasAnyRole("USER", "SELLER", "ADMIN")
                                .anyRequest().authenticated();
                    } else {
                        auth.anyRequest().permitAll();
                    }
                })
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(bearerTokenResolver)
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(jwtAuthenticationConverter)
                        )
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            objectMapper.writeValue(response.getOutputStream(),
                                    new ApiErrorResponse(401, "Unauthorized", "Jeton Bearer invalide, expire ou manquant", request.getRequestURI()));
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            objectMapper.writeValue(response.getOutputStream(),
                                    new ApiErrorResponse(403, "Forbidden", "Acces refuse pour cette ressource marketing", request.getRequestURI()));
                        })
                );

        return http.build();
    }

    @Bean
    @ConditionalOnMissingBean(JwtDecoder.class)
    public JwtDecoder jwtDecoder(JwtService hmacJwtService) {
        boolean hasOAuth2 = (jwkSetUri != null && !jwkSetUri.isBlank()) || (issuerUri != null && !issuerUri.isBlank());
        if (!hasOAuth2 && !hmacFallbackEnabled) {
            throw new IllegalStateException(
                    "Configuration securite invalide : definir OAUTH2_ISSUER_URI / OAUTH2_JWK_SET_URI ou activer MARKETING_HMAC_JWT_ENABLED avec JWT_SECRET");
        }

        OAuth2TokenValidator<Jwt> validator = buildJwtValidator();
        NimbusJwtDecoder oauth2Decoder = null;
        if (jwkSetUri != null && !jwkSetUri.isBlank()) {
            oauth2Decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri.trim()).build();
            oauth2Decoder.setJwtValidator(validator);
        } else if (issuerUri != null && !issuerUri.isBlank()) {
            oauth2Decoder = JwtDecoders.fromIssuerLocation(issuerUri.trim());
            oauth2Decoder.setJwtValidator(validator);
        }
        return new MarketingJwtDecoder(oauth2Decoder, hmacJwtService, hmacFallbackEnabled, objectMapper, validator);
    }

    public OAuth2TokenValidator<Jwt> buildJwtValidator() {
        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(new JwtTimestampValidator());
        if (expectedIssuer != null && !expectedIssuer.isBlank()) {
            validators.add(new JwtIssuerValidator(expectedIssuer.trim()));
        }
        Set<String> allowedAudiences = parseCommaSeparated(expectedAudience);
        if (!allowedAudiences.isEmpty()) {
            validators.add(jwt -> {
                List<String> aud = jwt.getAudience();
                if (aud != null && !Collections.disjoint(aud, allowedAudiences)) {
                    return OAuth2TokenValidatorResult.success();
                }
                return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                        "invalid_token",
                        "Audience JWT (aud) invalide ou absente",
                        null
                ));
            });
        }
        return new DelegatingOAuth2TokenValidator<>(validators);
    }

    private Set<String> parseCommaSeparated(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        Set<String> values = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            if (!part.isBlank()) {
                values.add(part.trim());
            }
        }
        return values;
    }

    @Bean
    public BearerTokenResolver bearerTokenResolver() {
        return request -> {
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization == null) {
                return null;
            }
            if (authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
                String token = authorization.substring(7).trim();
                return token.isEmpty() ? null : token;
            }
            return null;
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        config.setAllowedOriginPatterns(origins.isEmpty() ? List.of("http://localhost:*") : origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
