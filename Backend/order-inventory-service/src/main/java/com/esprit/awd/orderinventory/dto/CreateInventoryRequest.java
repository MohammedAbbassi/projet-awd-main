package com.esprit.awd.orderinventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class CreateInventoryRequest {

    @NotNull(message = "L'identifiant du produit est obligatoire")
    private Long productId;

    private Long storeId;
    private String sku;

    @NotNull(message = "La quantite disponible est obligatoire")
    @Min(value = 0, message = "La quantite disponible ne peut pas etre negative")
    private Integer quantityAvailable;

    @Min(value = 0, message = "Le seuil minimum ne peut pas etre negatif")
    private Integer minimumQuantity = 5;

    @DecimalMin(value = "0.0", inclusive = false, message = "Le prix unitaire doit etre positif")
    private BigDecimal unitPrice;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getQuantityAvailable() {
        return quantityAvailable;
    }

    public void setQuantityAvailable(Integer quantityAvailable) {
        this.quantityAvailable = quantityAvailable;
    }

    public Integer getMinimumQuantity() {
        return minimumQuantity;
    }

    public void setMinimumQuantity(Integer minimumQuantity) {
        this.minimumQuantity = minimumQuantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}
