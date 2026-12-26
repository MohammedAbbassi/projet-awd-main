package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Project goal returned by the API")
public record GoalResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Launch MVP")
        String title,

        @Schema(example = "Deploy a working MVP with core delivery tracking features")
        String description,

        @Schema(example = "2024-06-30")
        LocalDate deadline,

        @Schema(example = "TODO")
        String status,

        @Schema(description = "ID of the parent project", example = "1")
        Long projectId
) {}
