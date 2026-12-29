package com.tijara360.analytics.dto;

import java.time.LocalDateTime;

/**
 * KPI entry embedded in a report detail payload.
 */
public record KpiResponse(
        long id,
        String name,
        double value,
        String unit,
        LocalDateTime calculatedAt) {
}
