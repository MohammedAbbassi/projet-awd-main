package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Data used to fully update a startup project")
public record UpdateProjectRequest(

        @Schema(description = "Owner / user ID", example = "1")
        Integer ownerId,

        @Schema(description = "Project name", example = "EcoDelivery App v2")
        String name,

        @Schema(description = "Short description", example = "Updated sustainable last-mile delivery platform")
        String description,

        @Schema(description = "Business category", example = "GreenTech")
        String category,

        @Schema(description = "Current status (PLANNING, ACTIVE, PAUSED, COMPLETED)", example = "ACTIVE")
        String status,

        @Schema(description = "Creation timestamp (ISO-8601)", example = "2024-01-15T10:30:00")
        LocalDateTime createdAt
) {}
