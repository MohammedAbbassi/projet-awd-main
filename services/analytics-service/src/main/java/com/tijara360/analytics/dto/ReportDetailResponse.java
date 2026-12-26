package com.tijara360.analytics.dto;

import java.time.LocalDateTime;
import java.util.List;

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
        String exportFormat,
        List<KpiResponse> kpis) {
}
