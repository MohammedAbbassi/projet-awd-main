package com.esprit.awd.orderinventory.event;

public class StockLowPayload {

    private Long productId;
    private Integer quantity;
    private Integer minimumQuantity;

    public StockLowPayload() {
    }

    public StockLowPayload(Long productId, Integer quantity, Integer minimumQuantity) {
        this.productId = productId;
        this.quantity = quantity;
        this.minimumQuantity = minimumQuantity;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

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
}
