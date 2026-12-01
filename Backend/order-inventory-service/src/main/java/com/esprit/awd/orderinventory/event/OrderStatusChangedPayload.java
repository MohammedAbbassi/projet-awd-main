package com.esprit.awd.orderinventory.event;

public class OrderStatusChangedPayload {

    private Long orderId;
    private Long storeId;
    private String previousStatus;
    private String newStatus;

    public OrderStatusChangedPayload() {
    }

    public OrderStatusChangedPayload(Long orderId, Long storeId, String previousStatus, String newStatus) {
        this.orderId = orderId;
        this.storeId = storeId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(String previousStatus) {
        this.previousStatus = previousStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }
}
