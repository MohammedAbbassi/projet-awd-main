package com.tijara360.store.dto;
import jakarta.validation.constraints.NotBlank;
public record StoreRequest(@NotBlank String name, String description, String imageUrl) {}
