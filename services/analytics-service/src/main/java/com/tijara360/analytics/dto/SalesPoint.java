package com.tijara360.analytics.dto;

import java.time.LocalDate;

/**
 * One bucket of the time-series sales aggregation returned by GET /analytics/sales.
 */
public record SalesPoint(LocalDate period, long orders, double revenue) {
}
