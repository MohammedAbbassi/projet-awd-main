package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Data used to create a project task")
public record CreateTaskRequest(

        @Schema(description = "Task title", example = "Implement GPS tracking API integration")
        @NotBlank(message = "title is required")
        @Size(max = 255)
        String title,

        @Schema(description = "Detailed description of the task",
                example = "Integrate Google Maps API to provide real-time delivery tracking")
        @Size(max = 2000)
        String description,

        @Schema(description = "Due date (yyyy-MM-dd)", example = "2024-05-15")
        LocalDate dueDate,

        @Schema(description = "Status (TODO, IN_PROGRESS, COMPLETED)", example = "TODO")
        String status
) {}
