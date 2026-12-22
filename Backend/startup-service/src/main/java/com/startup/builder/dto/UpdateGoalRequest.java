package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Data used to fully update a project goal")
public record UpdateGoalRequest(

        @Schema(description = "Goal title", example = "Launch MVP with payment module")
        String title,

        @Schema(description = "Detailed description", example = "MVP with delivery tracking and integrated payment")
        String description,

        @Schema(description = "Target deadline (yyyy-MM-dd)", example = "2024-09-30")
        LocalDate deadline,

        @Schema(description = "Status (TODO, IN_PROGRESS, COMPLETED)", example = "IN_PROGRESS")
        String status
) {}
