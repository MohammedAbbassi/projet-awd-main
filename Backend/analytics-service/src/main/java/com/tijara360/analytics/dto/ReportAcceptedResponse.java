package com.tijara360.analytics.dto;

/**
 * Response payload of POST /reports: {"reportId": 101, "status": "PROCESSING"}.
 */
public record ReportAcceptedResponse(long reportId, String status) {
}
