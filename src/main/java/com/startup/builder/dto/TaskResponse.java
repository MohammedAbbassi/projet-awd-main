package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Project task returned by the API")
public record TaskResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Implement GPS tracking API integration")
        String title,

        @Schema(example = "Integrate Google Maps API to provide real-time delivery tracking")
        String description,

        @Schema(example = "2024-05-15")
        LocalDate dueDate,

        @Schema(example = "TODO")
        String status,

        @Schema(description = "ID of the parent goal", example = "1")
        Long goalId
) {}
