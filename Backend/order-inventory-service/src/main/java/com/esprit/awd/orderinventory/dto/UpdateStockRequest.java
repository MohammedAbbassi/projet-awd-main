package com.esprit.awd.orderinventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class UpdateStockRequest {

    @NotNull(message = "La quantite est obligatoire")
    @Min(value = 0, message = "La quantite ne peut pas etre negative")
    private Integer quantity;

    @Min(value = 0, message = "Le seuil minimum ne peut pas etre negatif")
    private Integer minimumQuantity;

    private Long storeId;

    @DecimalMin(value = "0.0", inclusive = false, message = "Le prix unitaire doit etre positif")
    private BigDecimal unitPrice;

    private String reason;

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Integer getMinimumQuantity() {
        return minimumQuantity;
    }

    public void setMinimumQuantity(Integer minimumQuantity) {
        this.minimumQuantity = minimumQuantity;
    }

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
