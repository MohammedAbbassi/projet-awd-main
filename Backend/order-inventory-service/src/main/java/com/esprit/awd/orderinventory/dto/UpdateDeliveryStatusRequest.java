package com.esprit.awd.orderinventory.dto;

import com.esprit.awd.orderinventory.model.DeliveryStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public class UpdateDeliveryStatusRequest {

    @NotNull(message = "Le statut de livraison est obligatoire")
    private DeliveryStatus status;

    private String carrier;
    private LocalDateTime deliveryDate;

    public DeliveryStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryStatus status) {
        this.status = status;
    }

    public String getCarrier() {
        return carrier;
    }

    public void setCarrier(String carrier) {
        this.carrier = carrier;
    }

    public LocalDateTime getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(LocalDateTime deliveryDate) {
        this.deliveryDate = deliveryDate;
    }
}
