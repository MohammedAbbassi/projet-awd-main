package com.tijara360.analytics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request body of POST /reports: {"type": "SUMMARY", "period": "MONTHLY"}.
 */
public record ReportRequest(
        @NotBlank(message = "report type must not be blank")
        String type,

        @NotBlank(message = "report period must not be blank")
        @Pattern(regexp = "DAILY|WEEKLY|MONTHLY|QUARTERLY|YEARLY",
                message = "period must be one of DAILY, WEEKLY, MONTHLY, QUARTERLY, YEARLY")
        String period) {
}
