package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Business plan returned by the API")
public record PlanResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Achieve 10% market share in urban delivery within 2 years")
        String objectives,

        @Schema(example = "SMEs in Paris with 5-50 employees")
        String targetAudience,

        @Schema(example = "SaaS subscription + per-delivery fee")
        String revenueModel,

        @Schema(example = "150000.00")
        Double estimatedBudget,

        @Schema(description = "ID of the parent project", example = "1")
        Long projectId
) {}
