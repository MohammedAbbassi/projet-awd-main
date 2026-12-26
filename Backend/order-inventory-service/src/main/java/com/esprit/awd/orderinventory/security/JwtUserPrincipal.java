package com.esprit.awd.orderinventory.security;

import java.security.Principal;
import java.util.List;
import java.util.Set;

public class JwtUserPrincipal implements Principal {

    private final String email;
    private final Long userId;
    private final List<String> roles;
    private final Set<Long> authorizedStoreIds;

    public JwtUserPrincipal(String email, Long userId, List<String> roles, Set<Long> authorizedStoreIds) {
        this.email = email;
        this.userId = userId;
        this.roles = roles != null ? roles : List.of();
        this.authorizedStoreIds = authorizedStoreIds != null ? authorizedStoreIds : Set.of();
    }

    @Override
    public String getName() {
        return email;
    }

    public String getEmail() {
        return email;
    }

    public Long getUserId() {
        return userId;
    }

    public List<String> getRoles() {
        return roles;
    }

    public Set<Long> getAuthorizedStoreIds() {
        return authorizedStoreIds;
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
