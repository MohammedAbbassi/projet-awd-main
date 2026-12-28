package com.tijara360.analytics.dto;

import java.time.LocalDate;

/**
 * One bucket of the time-series sales aggregation returned by GET /analytics/sales:
 * {"period": "2026-12-25", "orders": 3, "revenue": 1234.5}.
 */
public record SalesPoint(LocalDate period, long orders, double revenue) {
}
