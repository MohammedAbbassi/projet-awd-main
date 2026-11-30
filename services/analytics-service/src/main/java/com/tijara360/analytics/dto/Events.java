package com.tijara360.analytics.dto;

import java.time.LocalDateTime;

/**
 * Asynchronous business events consumed from RabbitMQ (SOP: inter-service communication).
 */
public class Events {

    public record OrderCreated(
            long orderId,
            long storeId,
            double totalAmount,
            java.util.List<OrderItem> items,
            LocalDateTime occurredAt) {
    }

    public record OrderItem(String productName, int quantity, double unitPrice) {
    }

    public record UserRegistered(long userId, String role, LocalDateTime occurredAt) {
    }

    public record PostPublished(long postId, long storeId, LocalDateTime occurredAt) {
    }
}
