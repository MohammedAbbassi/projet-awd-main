package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Startup project returned by the API")
public record ProjectResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "1")
        Integer ownerId,

        @Schema(example = "EcoDelivery App")
        String name,

        @Schema(example = "A sustainable last-mile delivery platform")
        String description,

        @Schema(example = "GreenTech")
        String category,

        @Schema(example = "PLANNING")
        String status,

        @Schema(example = "2024-01-15T10:30:00")
        LocalDateTime createdAt
) {}
