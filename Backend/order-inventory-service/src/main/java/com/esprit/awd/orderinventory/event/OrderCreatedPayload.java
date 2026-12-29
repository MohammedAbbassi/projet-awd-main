package com.esprit.awd.orderinventory.event;

import java.math.BigDecimal;

public class OrderCreatedPayload {

    private Long orderId;
    private Long storeId;
    private BigDecimal total;

    public OrderCreatedPayload() {
    }

    public OrderCreatedPayload(Long orderId, Long storeId, BigDecimal total) {
        this.orderId = orderId;
        this.storeId = storeId;
        this.total = total;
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

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
