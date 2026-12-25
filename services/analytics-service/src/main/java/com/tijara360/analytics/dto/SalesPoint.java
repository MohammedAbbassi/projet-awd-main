package com.tijara360.analytics.dto;

/**
 * One bucket of the time-series sales aggregation returned by GET /analytics/sales:
 * {"timestamp": "2026-12-25T00:00:00", "value": 1234.5}.
 */
public record SalesPoint(String timestamp, double value) {
}
