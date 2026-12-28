package com.tijara360.store.dto;
import jakarta.validation.constraints.NotBlank;
public record CategoryRequest(@NotBlank String name, String description) {}
