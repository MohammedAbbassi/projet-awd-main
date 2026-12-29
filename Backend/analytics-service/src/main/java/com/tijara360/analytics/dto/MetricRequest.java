package com.tijara360.analytics.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Create/update body for /metrics (KPI) CRUD endpoints.
 */
@Schema(description = "KPI metric payload")
public record MetricRequest(
        @Schema(description = "Metric name", example = "TOTAL_REVENUE")
        @NotBlank(message = "name must not be blank")
        String name,

        @Schema(description = "Numeric value", example = "128400.0")
        @NotNull(message = "value must not be null")
        Double value,

        @Schema(description = "Unit of measure", example = "TND")
        @NotBlank(message = "unit must not be blank")
        String unit,

        @Schema(description = "Merchant store identifier (optional)", example = "1")
        Long storeId,

        @Schema(description = "Owning report identifier (optional)", example = "1")
        Long reportId) {
}
