package com.esprit.awd.orderinventory.dto;

public class StockAvailabilityResponse {

    private Long productId;
    private int requestedQuantity;
    private int availableQuantity;
    private int minimumQuantity;
    private boolean available;
    private boolean lowStock;

    public StockAvailabilityResponse() {
    }

    public StockAvailabilityResponse(Long productId,
                                     int requestedQuantity,
                                     int availableQuantity,
                                     int minimumQuantity,
                                     boolean available,
                                     boolean lowStock) {
        this.productId = productId;
        this.requestedQuantity = requestedQuantity;
        this.availableQuantity = availableQuantity;
        this.minimumQuantity = minimumQuantity;
        this.available = available;
        this.lowStock = lowStock;
    }

    public Long getProductId() {
        return productId;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public int getMinimumQuantity() {
        return minimumQuantity;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isLowStock() {
        return lowStock;
    }
}
