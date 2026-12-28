package com.tijara360.store.event;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record ProductCreatedEvent(String eventId, String type, Instant occurredAt, Payload payload) {
 public static ProductCreatedEvent of(Long productId, Long storeId, BigDecimal price) {
  return new ProductCreatedEvent(UUID.randomUUID().toString(), "ProductCreated", Instant.now(),
   new Payload(productId, storeId, price));
 }
 public record Payload(Long productId, Long storeId, BigDecimal price) {}
}
