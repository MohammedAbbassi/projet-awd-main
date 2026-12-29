package com.tijara360.store.security;

import com.tijara360.store.entity.Store;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class StoreSecurityService {

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    public String currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return auth.getName();
    }

    public boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    public void assertOwnerOrAdmin(Store store) {
        if (!securityEnabled) {
            return;
        }
        if (isAdmin()) {
            return;
        }
        String userId = currentUserId();
        if (userId == null || store.getOwnerId() == null || !store.getOwnerId().equals(userId)) {
            throw new AccessDeniedException("Accès refusé : vous n'êtes pas propriétaire de cette boutique");
        }
    }
}