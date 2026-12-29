package com.esprit.awd.orderinventory.dto;

import jakarta.validation.constraints.NotNull;

public class CreateDeliveryRequest extends DeliveryRequest {

    @NotNull(message = "L'identifiant de la commande est obligatoire")
    private Long orderId;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }
}
