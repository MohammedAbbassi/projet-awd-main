package com.esprit.awd.orderinventory.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "stock_items", indexes = {
        @Index(name = "idx_stock_product_id", columnList = "productId"),
        @Index(name = "idx_stock_store_id", columnList = "storeId")
})
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long productId;

    private Long storeId;

    @Column(length = 80)
    private String sku;

    @Column(nullable = false)
    private Integer quantityAvailable = 0;

    @Column(nullable = false)
    private Integer quantityReserved = 0;

    @Column(nullable = false)
    private Integer minimumQuantity = 5;

    @Column(precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Version
    private Long version;

    @OneToMany(mappedBy = "inventory", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StockMovement> movements = new ArrayList<>();

    public Inventory() {
    }

    public Inventory(Long productId, Long storeId, Integer quantityAvailable, Integer minimumQuantity, BigDecimal unitPrice) {
        if (quantityAvailable != null && quantityAvailable < 0) {
            throw new IllegalArgumentException("La quantite disponible ne peut pas etre negative");
        }
        if (minimumQuantity != null && minimumQuantity < 0) {
            throw new IllegalArgumentException("Le seuil minimum ne peut pas etre negatif");
        }
        this.productId = productId;
        this.storeId = storeId;
        this.quantityAvailable = quantityAvailable != null ? quantityAvailable : 0;
        this.quantityReserved = 0;
        this.minimumQuantity = minimumQuantity != null ? minimumQuantity : 5;
        this.unitPrice = unitPrice;
        this.updatedAt = LocalDateTime.now();
    }

    @PrePersist
    @PreUpdate
    protected void validateInvariants() {
        if (this.quantityAvailable == null || this.quantityAvailable < 0) {
            throw new IllegalStateException("La quantite disponible ne peut pas etre negative");
        }
        if (this.quantityReserved == null || this.quantityReserved < 0) {
            throw new IllegalStateException("La quantite reservee ne peut pas etre negative");
        }
        this.updatedAt = LocalDateTime.now();
    }

    public boolean checkAvailability(int requestedQuantity) {
        return requestedQuantity > 0 && quantityAvailable >= requestedQuantity;
    }

    public boolean checkLowStock() {
        return quantityAvailable <= minimumQuantity;
    }

    public int getTotalQuantity() {
        return (quantityAvailable != null ? quantityAvailable : 0)
                + (quantityReserved != null ? quantityReserved : 0);
    }

    public void updateStock(int newQuantity) {
        if (newQuantity < 0) {
            throw new IllegalArgumentException("La quantite en stock ne peut pas etre negative");
        }
        this.quantityAvailable = newQuantity;
        this.updatedAt = LocalDateTime.now();
    }

    public void decrementStock(int quantity) {
        if (!checkAvailability(quantity)) {
            throw new IllegalStateException("Stock insuffisant pour le produit " + productId);
        }
        this.quantityAvailable -= quantity;
        this.updatedAt = LocalDateTime.now();
    }

    public void incrementStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La quantite a ajouter doit etre positive");
        }
        this.quantityAvailable += quantity;
        this.updatedAt = LocalDateTime.now();
    }

    public void reserveQuantity(int quantity) {
        if (!checkAvailability(quantity)) {
            throw new IllegalStateException("Stock insuffisant pour reserver le produit " + productId);
        }
        this.quantityAvailable -= quantity;
        this.quantityReserved = (this.quantityReserved != null ? this.quantityReserved : 0) + quantity;
        this.updatedAt = LocalDateTime.now();
    }

    public void releaseReservedQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La quantite a liberer doit etre positive");
        }
        int currentReserved = this.quantityReserved != null ? this.quantityReserved : 0;
        if (currentReserved < quantity) {
            throw new IllegalStateException("Quantite reservee insuffisante pour le produit " + productId);
        }
        this.quantityReserved = currentReserved - quantity;
        this.quantityAvailable += quantity;
        this.updatedAt = LocalDateTime.now();
    }

    public void commitReservedQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La quantite a confirmer doit etre positive");
        }
        int currentReserved = this.quantityReserved != null ? this.quantityReserved : 0;
        if (currentReserved < quantity) {
            throw new IllegalStateException("Quantite reservee insuffisante pour finaliser la sortie du produit " + productId);
        }
        this.quantityReserved = currentReserved - quantity;
        this.updatedAt = LocalDateTime.now();
    }

    public void addMovement(StockMovement movement) {
        movements.add(movement);
        movement.setInventory(this);
    }

    public Long getId() {
        return id;
    }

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

    public Integer getQuantityReserved() {
        return quantityReserved;
    }

    public void setQuantityReserved(Integer quantityReserved) {
        this.quantityReserved = quantityReserved;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public List<StockMovement> getMovements() {
        return movements;
    }
}
