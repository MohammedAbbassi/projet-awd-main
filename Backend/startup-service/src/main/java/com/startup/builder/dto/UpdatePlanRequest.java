package com.startup.builder.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Data used to fully update a business plan")
public record UpdatePlanRequest(

        @Schema(description = "Strategic objectives", example = "Achieve 15% market share by year 3")
        String objectives,

        @Schema(description = "Target audience", example = "Enterprise logistics in Île-de-France")
        String targetAudience,

        @Schema(description = "Revenue model", example = "Enterprise licence + API fees")
        String revenueModel,

        @Schema(description = "Estimated budget in EUR", example = "250000.00")
        Double estimatedBudget
) {}
