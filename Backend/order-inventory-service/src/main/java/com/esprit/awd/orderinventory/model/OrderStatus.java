package com.esprit.awd.orderinventory.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Statuts du cycle de vie d'une commande avec validation des transitions.
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    public Set<OrderStatus> allowedNextStatuses() {
        return switch (this) {
            case PENDING -> EnumSet.of(CONFIRMED, PROCESSING, CANCELLED);
            case CONFIRMED -> EnumSet.of(PROCESSING, SHIPPED, CANCELLED);
            case PROCESSING -> EnumSet.of(SHIPPED, CANCELLED);
            case SHIPPED -> EnumSet.of(DELIVERED, CANCELLED);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        return target != null && allowedNextStatuses().contains(target);
    }

    public boolean isModifiable() {
        return this == PENDING || this == CONFIRMED;
    }
}
