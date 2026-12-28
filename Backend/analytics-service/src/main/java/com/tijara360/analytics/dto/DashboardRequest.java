package com.tijara360.analytics.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Create/update body for /dashboards.
 */
@Schema(description = "Dashboard configuration payload")
public record DashboardRequest(
        @Schema(description = "Display name of the dashboard", example = "Boutique Kairouan")
        @NotBlank(message = "name must not be blank")
        @Size(max = 255, message = "name must be at most 255 characters")
        String name,

        @Schema(description = "Merchant store identifier (optional)", example = "1")
        Long storeId) {
}
