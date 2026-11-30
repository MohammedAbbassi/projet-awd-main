package com.tijara360.store.dto;
import com.tijara360.store.entity.Product;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record ProductResponse(Long productId, Long storeId, String title, BigDecimal price,
 Long categoryId, String status, String description, String imageUrl, LocalDateTime createdAt) {
 public static ProductResponse from(Product p) {
  return new ProductResponse(p.getId(), p.getStore().getId(), p.getTitle(), p.getPrice(),
   p.getCategory()==null?null:p.getCategory().getId(), p.getStatus(), p.getDescription(), p.getImageUrl(), p.getCreatedAt());
 }
}
