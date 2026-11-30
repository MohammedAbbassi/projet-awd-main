package com.esprit.awd.orderinventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class CreateOrderRequest {

    @NotNull(message = "L'identifiant de la boutique est obligatoire")
    private Long storeId;

    private Long customerId;

    @Valid
    private CustomerInfoDto customer;

    @NotEmpty(message = "La commande doit contenir au moins un article")
    @Valid
    private List<OrderItemRequest> items;

    @Valid
    private DeliveryRequest delivery;

    private String notes;

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public CustomerInfoDto getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerInfoDto customer) {
        this.customer = customer;
    }

    public List<OrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<OrderItemRequest> items) {
        this.items = items;
    }

    public DeliveryRequest getDelivery() {
        return delivery;
    }

    public void setDelivery(DeliveryRequest delivery) {
        this.delivery = delivery;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
