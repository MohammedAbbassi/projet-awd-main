package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data used to create a business idea")
public record CreateIdeaRequest(

        @Schema(description = "Idea title", example = "AI-powered route optimization")
        @NotBlank(message = "title is required")
        @Size(max = 255)
        String title,

        @Schema(description = "Detailed description of the idea", example = "Use ML models to optimize delivery routes in real-time")
        @Size(max = 2000)
        String description,

        @Schema(description = "Target market segment", example = "Urban SMEs needing last-mile logistics")
        String targetMarket,

        @Schema(description = "Problem the idea solves", example = "High fuel costs and delivery delays in city centres")
        @Size(max = 2000)
        String problemSolved
) {}
