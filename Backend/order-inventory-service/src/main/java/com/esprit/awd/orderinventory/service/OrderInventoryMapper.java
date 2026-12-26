package com.esprit.awd.orderinventory.service;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.model.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderInventoryMapper {

    public OrderResponse toOrderResponse(Order order) {
        OrderResponse response = new OrderResponse();
        response.setOrderId(order.getId());
        response.setOrderNumber(order.getOrderNumber());
        response.setStoreId(order.getStoreId());
        response.setCustomerId(order.getCustomerId());
        response.setCustomerName(order.getCustomerName());
        response.setCustomerEmail(order.getCustomerEmail());
        response.setCustomerPhone(order.getCustomerPhone());
        response.setOrderDate(order.getOrderDate());
        response.setCreatedAt(order.getCreatedAt());
        response.setUpdatedAt(order.getUpdatedAt());
        response.setTotal(order.getTotalAmount());
        response.setStatus(order.getStatus());
        response.setNotes(order.getNotes());

        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(this::toOrderItemResponse)
                .toList();
        response.setItems(itemResponses);

        if (order.getDelivery() != null) {
            response.setDelivery(toDeliveryResponse(order.getDelivery()));
        }
        return response;
    }

    public OrderItemResponse toOrderItemResponse(OrderItem item) {
        OrderItemResponse response = new OrderItemResponse();
        response.setId(item.getId());
        response.setProductId(item.getProductId());
        response.setProductName(item.getProductName());
        response.setQuantity(item.getQuantity());
        response.setUnitPrice(item.getUnitPrice());
        response.setSubtotal(item.calculateSubtotal());
        return response;
    }

    public DeliveryResponse toDeliveryResponse(Delivery delivery) {
        DeliveryResponse response = new DeliveryResponse();
        response.setId(delivery.getId());
        if (delivery.getOrder() != null) {
            response.setOrderId(delivery.getOrder().getId());
            response.setOrderNumber(delivery.getOrder().getOrderNumber());
        }
        response.setAddress(delivery.getAddress());
        response.setCity(delivery.getCity());
        response.setCountry(delivery.getCountry());
        response.setEstimatedDeliveryDate(delivery.getEstimatedDeliveryDate());
        response.setDeliveryDate(delivery.getDeliveryDate());
        response.setStatus(delivery.getStatus());
        response.setTrackingNumber(delivery.getTrackingNumber());
        response.setCarrier(delivery.getCarrier());
        response.setCreatedAt(delivery.getCreatedAt());
        response.setUpdatedAt(delivery.getUpdatedAt());
        return response;
    }

    public InventoryResponse toInventoryResponse(Inventory inventory) {
        InventoryResponse response = new InventoryResponse();
        response.setId(inventory.getId());
        response.setProductId(inventory.getProductId());
        response.setStoreId(inventory.getStoreId());
        response.setSku(inventory.getSku());
        response.setQuantityAvailable(inventory.getQuantityAvailable());
        response.setQuantityReserved(inventory.getQuantityReserved());
        response.setTotalQuantity(inventory.getTotalQuantity());
        response.setMinimumQuantity(inventory.getMinimumQuantity());
        response.setLowStock(inventory.checkLowStock());
        response.setUnitPrice(inventory.getUnitPrice());
        response.setUpdatedAt(inventory.getUpdatedAt());
        return response;
    }

    public StockMovementResponse toStockMovementResponse(StockMovement movement) {
        StockMovementResponse response = new StockMovementResponse();
        response.setId(movement.getId());
        if (movement.getInventory() != null) {
            response.setInventoryId(movement.getInventory().getId());
            response.setProductId(movement.getInventory().getProductId());
        }
        response.setMovementType(movement.getMovementType());
        response.setQuantity(movement.getQuantity());
        response.setPreviousQuantity(movement.getPreviousQuantity());
        response.setNewQuantity(movement.getNewQuantity());
        response.setMovementDate(movement.getMovementDate());
        response.setCreatedAt(movement.getCreatedAt());
        response.setReason(movement.getReason());
        response.setReferenceId(movement.getReferenceId());
        return response;
    }
}
