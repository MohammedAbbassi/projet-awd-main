package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Data used to fully update a project task")
public record UpdateTaskRequest(

        @Schema(description = "Task title", example = "Implement GPS tracking API integration v2")
        String title,

        @Schema(description = "Detailed description", example = "Integrate HERE Maps API as a fallback")
        String description,

        @Schema(description = "Due date (yyyy-MM-dd)", example = "2024-07-15")
        LocalDate dueDate,

        @Schema(description = "Status (TODO, IN_PROGRESS, COMPLETED)", example = "IN_PROGRESS")
        String status
) {}
