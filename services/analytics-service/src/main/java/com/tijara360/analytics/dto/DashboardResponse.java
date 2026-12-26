package com.tijara360.analytics.dto;

import java.util.List;

/**
 * Response payload of GET /analytics/dashboard:
 * {"storeId": ..., "period": "MONTH", "revenue": ..., "orders": ..., "topProducts": [...]}.
 */
public record DashboardResponse(
        Long storeId,
        String period,
        double revenue,
        long orders,
        List<TopProduct> topProducts) {

    public record TopProduct(String productName, long quantitySold, double revenue) {
    }
}
