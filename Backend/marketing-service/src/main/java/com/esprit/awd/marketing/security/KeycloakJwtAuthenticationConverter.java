package com.esprit.awd.marketing.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Convertit un JWT OIDC Keycloak (realm_access / resource_access) ou JWT identity-service (roles)
 * en JwtAuthenticationToken Spring Security avec principal email/username et roles normalises (ROLE_*).
 */
@Component
public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Value("${marketing.security.keycloak.client-id:}")
    private String keycloakClientId;

    @Value("${marketing.security.keycloak.include-resource-roles:false}")
    private boolean includeAllResourceRoles;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        String principalName = resolvePrincipalName(jwt);
        return new JwtAuthenticationToken(jwt, authorities, principalName);
    }

    private String resolvePrincipalName(Jwt jwt) {
        String email = jwt.getClaimAsString("email");
        Object emailVerified = jwt.getClaim("email_verified");
        if (email != null && !email.isBlank() && !Boolean.FALSE.equals(emailVerified)) {
            return email.trim();
        }
        String preferredUsername = jwt.getClaimAsString("preferred_username");
        if (preferredUsername != null && !preferredUsername.isBlank()) {
            return preferredUsername.trim();
        }
        return jwt.getSubject();
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        // 1. Keycloak realm_access.roles
        Object realmAccessObj = jwt.getClaim("realm_access");
        if (realmAccessObj instanceof Map<?, ?> realmAccess) {
            addRoleCollection(authorities, realmAccess.get("roles"));
        }

        // 2. Keycloak resource_access.<clientId>.roles (si configure)
        Object resourceAccessObj = jwt.getClaim("resource_access");
        if (resourceAccessObj instanceof Map<?, ?> resourceAccess) {
            if (keycloakClientId != null && !keycloakClientId.isBlank()) {
                Object clientEntry = resourceAccess.get(keycloakClientId.trim());
                if (clientEntry instanceof Map<?, ?> clientMap) {
                    addRoleCollection(authorities, clientMap.get("roles"));
                }
            } else if (includeAllResourceRoles) {
                for (Object entry : resourceAccess.values()) {
                    if (entry instanceof Map<?, ?> clientMap) {
                        addRoleCollection(authorities, clientMap.get("roles"));
                    }
                }
            }
        }

        // 3. Identity-service / custom JWT "roles" claim
        addRoleCollection(authorities, jwt.getClaim("roles"));

        // 4. Standard OAuth2 scopes ("scope" or "scp")
        Object scopeObj = jwt.getClaim("scope");
        if (scopeObj instanceof String scopeStr && !scopeStr.isBlank()) {
            for (String scope : scopeStr.trim().split("\\s+")) {
                authorities.add(new SimpleGrantedAuthority("SCOPE_" + scope));
            }
        } else if (jwt.getClaim("scp") instanceof Collection<?> scpList) {
            for (Object item : scpList) {
                if (item != null && !item.toString().isBlank()) {
                    authorities.add(new SimpleGrantedAuthority("SCOPE_" + item.toString().trim()));
                }
            }
        }

        return authorities;
    }

    private void addRoleCollection(Set<GrantedAuthority> target, Object rawRoles) {
        if (!(rawRoles instanceof Collection<?> collection)) {
            return;
        }
        for (Object rawRole : collection) {
            if (rawRole == null) {
                continue;
            }
            String role = rawRole.toString().trim().toUpperCase(Locale.ROOT);
            if (role.isEmpty()) {
                continue;
            }
            String normalized = role.startsWith("ROLE_") ? role : "ROLE_" + role;
            target.add(new SimpleGrantedAuthority(normalized));
        }
    }
}
