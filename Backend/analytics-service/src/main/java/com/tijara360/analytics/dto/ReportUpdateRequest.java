package com.tijara360.analytics.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Partial update body of PUT /reports/{id}. Every field is optional; only the
 * non-null fields are applied to the stored report.
 */
@Schema(description = "Fields to update on an existing report")
public record ReportUpdateRequest(
        @Schema(description = "Report title", example = "Monthly sales report")
        @Size(max = 255, message = "title must be at most 255 characters")
        String title,

        @Schema(description = "SUMMARY, SALES, KPI, INVENTORY or AUDIENCE", example = "SALES")
        String type,

        @Schema(description = "DAILY, WEEKLY, MONTHLY, QUARTERLY or YEARLY", example = "MONTHLY")
        @Pattern(regexp = "DAILY|WEEKLY|MONTHLY|QUARTERLY|YEARLY",
                message = "period must be one of DAILY, WEEKLY, MONTHLY, QUARTERLY, YEARLY")
        String period,

        @Schema(description = "Export format", example = "PDF")
        @Size(max = 32, message = "exportFormat must be at most 32 characters")
        String exportFormat,

        @Schema(description = "PROCESSING, COMPLETED or FAILED", example = "COMPLETED")
        String status) {
}
