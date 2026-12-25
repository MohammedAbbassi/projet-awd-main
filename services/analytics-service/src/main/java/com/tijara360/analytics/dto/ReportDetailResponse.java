package com.tijara360.analytics.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Detailed AnalyticsReport payload returned by GET /reports/{id}.
 */
public record ReportDetailResponse(
        long id,
        String title,
        String reportType,
        String status,
        String period,
        LocalDateTime generatedAt,
        List<KpiResponse> kpis) {
}
