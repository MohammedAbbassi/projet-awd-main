package com.tijara360.analytics.web;

import com.tijara360.analytics.dto.DashboardResponse;
import com.tijara360.analytics.dto.SalesPoint;
import com.tijara360.analytics.service.AnalyticsQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Stateless analytics read endpoints, routed through the API Gateway (SOP-101).
 */
@RestController
@RequestMapping("/analytics")
@Tag(name = "Analytics", description = "Dashboard and sales analytics endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AnalyticsController {

    private final AnalyticsQueryService queryService;

    public AnalyticsController(AnalyticsQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Dashboard KPIs",
            description = "Returns revenue, order count and top-selling products for a store and period.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = DashboardResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid period"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<DashboardResponse> dashboard(
            @Parameter(description = "Store identifier")
            @RequestParam(name = "storeId", required = false) Long storeId,
            @Parameter(description = "TODAY, WEEK, MONTH, QUARTER or YEAR")
            @RequestParam(name = "period", required = false) String period) {
        return ResponseEntity.ok(queryService.buildDashboard(storeId, period));
    }

    @GetMapping("/sales")
    @Operation(summary = "Sales time series",
            description = "Returns time-series sales data points {period, orders, revenue} grouped by DAY, WEEK or MONTH.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = SalesPoint.class)))),
            @ApiResponse(responseCode = "400", description = "Bad request - invalid dates or groupBy"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<List<SalesPoint>> sales(
            @Parameter(description = "Inclusive start date (yyyy-MM-dd)", required = true)
            @RequestParam("from") String from,
            @Parameter(description = "Inclusive end date (yyyy-MM-dd)", required = true)
            @RequestParam("to") String to,
            @Parameter(description = "DAY, WEEK or MONTH")
            @RequestParam(name = "groupBy", required = false) String groupBy) {
        return ResponseEntity.ok(queryService.salesSeries(from, to, groupBy));
    }
}
