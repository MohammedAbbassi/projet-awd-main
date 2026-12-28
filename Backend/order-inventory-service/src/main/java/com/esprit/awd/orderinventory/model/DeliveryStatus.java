package com.esprit.awd.orderinventory.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Statuts du suivi de livraison d'une commande avec validation des transitions.
 */
public enum DeliveryStatus {
    PENDING,
    PREPARING,
    IN_TRANSIT,
    DELIVERED,
    FAILED,
    RETURNED;

    public Set<DeliveryStatus> allowedNextStatuses() {
        return switch (this) {
            case PENDING -> EnumSet.of(PREPARING, IN_TRANSIT, DELIVERED, FAILED);
            case PREPARING -> EnumSet.of(IN_TRANSIT, DELIVERED, FAILED);
            case IN_TRANSIT -> EnumSet.of(DELIVERED, FAILED, RETURNED);
            case FAILED -> EnumSet.of(PREPARING, IN_TRANSIT, RETURNED);
            case DELIVERED -> EnumSet.of(RETURNED);
            case RETURNED -> EnumSet.noneOf(DeliveryStatus.class);
        };
    }

    public boolean canTransitionTo(DeliveryStatus target) {
        return target != null && allowedNextStatuses().contains(target);
    }
}
