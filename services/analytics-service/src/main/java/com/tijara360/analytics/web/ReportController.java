package com.tijara360.analytics.web;

import com.tijara360.analytics.dto.ReportAcceptedResponse;
import com.tijara360.analytics.dto.ReportDetailResponse;
import com.tijara360.analytics.dto.ReportRequest;
import com.tijara360.analytics.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Report lifecycle endpoints: POST returns 202 Accepted while the report is
 * generated asynchronously; GET returns the report with its computed KPIs.
 */
@RestController
@RequestMapping("/reports")
@Tag(name = "Reports", description = "Automated statistical report generation")
@SecurityRequirement(name = "bearerAuth")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    @Operation(summary = "Request a report generation",
            description = "Accepts the report request and processes it asynchronously.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Accepted for processing",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportAcceptedResponse.class))),
            @ApiResponse(responseCode = "400", description = "Bad request - validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<ReportAcceptedResponse> createReport(
            @Valid @RequestBody ReportRequest request) {
        long reportId = reportService.submitReport(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new ReportAcceptedResponse(reportId, "PROCESSING"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch a report by id",
            description = "Returns the detailed AnalyticsReport object including its KPIs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportDetailResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Report not found")
    })
    public ResponseEntity<ReportDetailResponse> getReport(@PathVariable("id") long id) {
        return ResponseEntity.ok(reportService.getReport(id));
    }
}
