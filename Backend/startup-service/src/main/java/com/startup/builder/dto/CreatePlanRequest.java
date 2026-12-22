package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data used to create or update a business plan")
public record CreatePlanRequest(

        @Schema(description = "Strategic objectives of the plan",
                example = "Achieve 10% market share in urban delivery within 2 years")
        @NotBlank(message = "objectives are required")
        @Size(max = 3000)
        String objectives,

        @Schema(description = "Target audience description", example = "SMEs in Paris with 5-50 employees")
        String targetAudience,

        @Schema(description = "Revenue model", example = "SaaS subscription + per-delivery fee")
        String revenueModel,

        @Schema(description = "Estimated budget in EUR", example = "150000.00")
        Double estimatedBudget
) {}
