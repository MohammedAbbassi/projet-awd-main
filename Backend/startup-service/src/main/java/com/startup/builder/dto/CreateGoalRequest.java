package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Data used to create a project goal")
public record CreateGoalRequest(

        @Schema(description = "Goal title", example = "Launch MVP")
        @NotBlank(message = "title is required")
        @Size(max = 255)
        String title,

        @Schema(description = "Detailed description of what success looks like",
                example = "Deploy a working MVP with core delivery tracking features")
        @Size(max = 2000)
        String description,

        @Schema(description = "Target deadline (yyyy-MM-dd)", example = "2024-06-30")
        LocalDate deadline,

        @Schema(description = "Status (TODO, IN_PROGRESS, COMPLETED)", example = "TODO")
        String status
) {}
