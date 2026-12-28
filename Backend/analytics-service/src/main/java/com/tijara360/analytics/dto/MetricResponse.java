package com.tijara360.analytics.dto;

import java.time.LocalDateTime;

/**
 * KPI metric returned by /metrics CRUD endpoints.
 */
public record MetricResponse(
        Long id,
        String name,
        double value,
        String unit,
        LocalDateTime calculatedAt,
        Long storeId,
        Long reportId) {
}
