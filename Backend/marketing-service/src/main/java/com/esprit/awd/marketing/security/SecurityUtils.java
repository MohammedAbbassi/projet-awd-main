package com.esprit.awd.marketing.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityUtils {

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    @Value("${app.security.default-user:seller@esprit.tn}")
    private String defaultUserEmail;

    public String getCurrentUserEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null || "anonymousUser".equals(auth.getName())) {
            if (!securityEnabled) {
                return defaultUserEmail;
            }
            throw new AccessDeniedException("Utilisateur non authentifie");
        }
        return auth.getName();
    }

    public boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities() == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> "ROLE_ADMIN".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role));
    }

    public void assertOwnership(String ownerEmail) {
        if (isAdmin()) {
            return;
        }
        String currentEmail = getCurrentUserEmail();
        if (ownerEmail == null || !ownerEmail.equalsIgnoreCase(currentEmail)) {
            throw new AccessDeniedException("Vous n'etes pas autorise a acceder a cette ressource marketing");
        }
    }
}
