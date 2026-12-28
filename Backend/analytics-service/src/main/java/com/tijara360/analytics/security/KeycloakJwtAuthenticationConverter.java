package com.tijara360.analytics.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Maps Keycloak realm/client roles to Spring ROLE_* authorities and preserves
 * the stable userId/uid/sub identity as Authentication.getName().
 */
@Component
public class KeycloakJwtAuthenticationConverter
        implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        addRoles(authorities, jwt.getClaims().get("roles"));
        addRoles(authorities, jwt.getClaims().get("authorities"));
        addRealmRoles(authorities, jwt.getClaims().get("realm_access"));
        addClientRoles(authorities, jwt.getClaims().get("resource_access"));

        Object rawUserId = jwt.getClaims().get("userId");
        if (rawUserId == null) {
            rawUserId = jwt.getClaims().get("uid");
        }
        String userId = rawUserId != null ? String.valueOf(rawUserId) : jwt.getSubject();

        return new JwtAuthenticationToken(jwt, authorities, userId);
    }

    private void addRealmRoles(Set<GrantedAuthority> target, Object rawRealmAccess) {
        if (rawRealmAccess instanceof Map<?, ?> realmAccess) {
            addRoles(target, realmAccess.get("roles"));
        }
    }

    private void addClientRoles(Set<GrantedAuthority> target, Object rawResourceAccess) {
        if (!(rawResourceAccess instanceof Map<?, ?> resourceAccess)) {
            return;
        }
        for (Object rawClient : resourceAccess.values()) {
            if (rawClient instanceof Map<?, ?> client) {
                addRoles(target, client.get("roles"));
            }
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
