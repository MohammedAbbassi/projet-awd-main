package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Business idea returned by the API")
public record IdeaResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "AI-powered route optimization")
        String title,

        @Schema(example = "Use ML models to optimize delivery routes in real-time")
        String description,

        @Schema(example = "Urban SMEs needing last-mile logistics")
        String targetMarket,

        @Schema(example = "High fuel costs and delivery delays in city centres")
        String problemSolved,

        @Schema(description = "ID of the parent project", example = "1")
        Long projectId
) {}
