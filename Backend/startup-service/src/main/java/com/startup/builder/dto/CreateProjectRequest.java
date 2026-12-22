package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Schema(description = "Data used to create a startup project")
public record CreateProjectRequest(

        @Schema(description = "Owner / user ID", example = "1")
        Integer ownerId,

        @Schema(description = "Project name", example = "EcoDelivery App")
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        @Schema(description = "Short description of the project", example = "A sustainable last-mile delivery platform")
        @Size(max = 2000)
        String description,

        @Schema(description = "Business category", example = "GreenTech")
        String category,

        @Schema(description = "Current status (PLANNING, ACTIVE, PAUSED, COMPLETED)", example = "PLANNING")
        String status,

        @Schema(description = "Creation timestamp (ISO-8601). Defaults to now if omitted.",
                example = "2024-01-15T10:30:00")
        LocalDateTime createdAt
) {}
