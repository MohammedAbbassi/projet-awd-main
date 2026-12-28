package com.tijara360.analytics.dto;

import java.time.LocalDateTime;

/**
 * Persisted dashboard configuration returned by /dashboards CRUD endpoints.
 */
public record DashboardEntityResponse(
        Long id,
        String name,
        Long storeId,
        LocalDateTime createdAt,
        int reportCount) {
}
