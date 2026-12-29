package com.esprit.awd.orderinventory.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items", indexes = {
        @Index(name = "idx_order_items_product_id", columnList = "productId"),
        @Index(name = "idx_order_items_inventory_id", columnList = "inventory_id")
})
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;

    @Column(nullable = false)
    private Long productId;

    @Column(length = 150)
    private String productName;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    public OrderItem() {
    }

    public OrderItem(Inventory inventory, String productName, Integer quantity, BigDecimal unitPrice) {
        this.inventory = inventory;
        this.productId = inventory != null ? inventory.getProductId() : null;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = calculateSubtotal();
    }

    @PrePersist
    @PreUpdate
    protected void syncSubtotal() {
        this.subtotal = calculateSubtotal();
    }

    public BigDecimal calculateSubtotal() {
        if (unitPrice == null || quantity == null) {
            this.subtotal = BigDecimal.ZERO;
            return BigDecimal.ZERO;
        }
        this.subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
        return this.subtotal;
    }

    public void updateQuantity(Integer newQuantity) {
        if (newQuantity == null || newQuantity <= 0) {
            throw new IllegalArgumentException("La quantite doit etre strictement positive");
        }
        this.quantity = newQuantity;
        calculateSubtotal();
    }

    public boolean checkInventoryAvailability(int requestedQuantity) {
        return inventory != null && inventory.checkAvailability(requestedQuantity);
    }

    public Long getId() {
        return id;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
        if (inventory != null) {
            this.productId = inventory.getProductId();
        }
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
        calculateSubtotal();
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
        calculateSubtotal();
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }
}
