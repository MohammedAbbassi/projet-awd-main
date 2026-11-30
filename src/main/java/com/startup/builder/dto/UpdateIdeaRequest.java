package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Data used to fully update a business idea")
public record UpdateIdeaRequest(

        @Schema(description = "Idea title", example = "AI-powered route optimization v2")
        String title,

        @Schema(description = "Detailed description", example = "Updated ML-based route optimization")
        String description,

        @Schema(description = "Target market segment", example = "Enterprise logistics companies")
        String targetMarket,

        @Schema(description = "Problem the idea solves", example = "Reducing carbon footprint of last-mile delivery")
        String problemSolved
) {}
