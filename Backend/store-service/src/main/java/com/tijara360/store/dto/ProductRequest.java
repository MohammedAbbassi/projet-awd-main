package com.tijara360.store.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record ProductRequest(@NotBlank @Size(max=160) String title,
 @NotNull @DecimalMin(value="0.0", inclusive=false) @Digits(integer=10,fraction=2) BigDecimal price,
 Long categoryId, @Size(max=1000) String description, @Size(max=500) String imageUrl) {}
