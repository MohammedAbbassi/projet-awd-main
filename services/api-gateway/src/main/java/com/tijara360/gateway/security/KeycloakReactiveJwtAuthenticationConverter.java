package com.tijara360.gateway.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Converts Keycloak realm/client roles to Spring ROLE_* authorities. */
public class KeycloakReactiveJwtAuthenticationConverter
        implements Converter<Jwt, Mono<AbstractAuthenticationToken>> {

    @Override
    public Mono<AbstractAuthenticationToken> convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        addRoles(authorities, jwt.getClaims().get("roles"));
        addRoles(authorities, jwt.getClaims().get("authorities"));
        addNestedRoles(authorities, jwt.getClaims().get("realm_access"));
        Object resourceAccess = jwt.getClaims().get("resource_access");
        if (resourceAccess instanceof Map<?, ?> clients) {
            clients.values().forEach(client -> addNestedRoles(authorities, client));
        }

        Object rawUserId = jwt.getClaims().get("userId");
        if (rawUserId == null) {
            rawUserId = jwt.getClaims().get("uid");
        }
        String userId = rawUserId != null ? String.valueOf(rawUserId) : jwt.getSubject();
        return Mono.just(new JwtAuthenticationToken(jwt, authorities, userId));
    }

    private void addNestedRoles(Set<GrantedAuthority> target, Object rawClientOrRealm) {
        if (rawClientOrRealm instanceof Map<?, ?> claims) {
            addRoles(target, claims.get("roles"));
        }
    }

    private void addRoles(Set<GrantedAuthority> target, Object rawRoles) {
        if (rawRoles instanceof Collection<?> roles) {
            roles.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .map(this::toAuthority)
                    .forEach(target::add);
        } else if (rawRoles instanceof String roleText) {
            for (String role : roleText.split("[,\\s]+")) {
                if (!role.isBlank()) {
                    target.add(toAuthority(role));
                }
            }
        }
    }

    private GrantedAuthority toAuthority(String role) {
        String normalized = role.trim().toUpperCase();
        return new SimpleGrantedAuthority(normalized.startsWith("ROLE_")
                ? normalized : "ROLE_" + normalized);
    }
}
