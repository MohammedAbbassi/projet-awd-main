package com.esprit.awd.orderinventory.security;

import com.esprit.awd.orderinventory.model.Order;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Verifie la propriete des ressources (boutique / client) a partir du JWT valide.
 * Si identity-service n'emet pas encore les claims storeIds/userId, les roles ROLE_SELLER/ROLE_ADMIN
 * restent compatibles tout en appliquant strictement les restrictions des que ces claims sont presents.
 */
@Component
public class StoreAuthorizationService {

    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    public void verifyStoreAccess(Long storeId) {
        if (!securityEnabled || storeId == null) {
            return;
        }
        JwtUserPrincipal principal = currentPrincipal();
        if (principal == null || principal.hasRole("ROLE_ADMIN")) {
            return;
        }
        Set<Long> authorizedStoreIds = principal.getAuthorizedStoreIds();
        if (!authorizedStoreIds.isEmpty() && !authorizedStoreIds.contains(storeId)) {
            throw new AccessDeniedException("Acces refuse a la boutique " + storeId);
        }
    }

    public void verifyOrderAccess(Order order) {
        if (!securityEnabled || order == null) {
            return;
        }
        JwtUserPrincipal principal = currentPrincipal();
        if (principal == null || principal.hasRole("ROLE_ADMIN")) {
            return;
        }
        if (principal.hasRole("ROLE_SELLER")) {
            verifyStoreAccess(order.getStoreId());
            return;
        }
        if (principal.hasRole("ROLE_USER") && principal.getUserId() != null
                && order.getCustomerId() != null
                && !principal.getUserId().equals(order.getCustomerId())) {
            throw new AccessDeniedException("Acces refuse a la commande " + order.getId());
        }
        verifyStoreAccess(order.getStoreId());
    }

    public void verifyStoreManagementAccess(Long storeId) {
        if (!securityEnabled) {
            return;
        }
        JwtUserPrincipal principal = currentPrincipal();
        if (principal == null) {
            return;
        }
        if (!principal.hasRole("ROLE_ADMIN") && !principal.hasRole("ROLE_SELLER")) {
            throw new AccessDeniedException("Role vendeur ou administrateur requis pour gerer les stocks");
        }
        verifyStoreAccess(storeId);
    }

    private JwtUserPrincipal currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof JwtUserPrincipal principal) {
            return principal;
        }
        return null;
    }
}
