package com.tijara360.analytics.dto;

import java.time.LocalDateTime;

/**
 * Detailed AnalyticsReport payload returned by GET /reports/{id}.
 */
public record ReportDetailResponse(
        long reportId,
        String title,
        String type,
        String status,
        String period,
        LocalDateTime generatedAt,
        String exportFormat) {
}
