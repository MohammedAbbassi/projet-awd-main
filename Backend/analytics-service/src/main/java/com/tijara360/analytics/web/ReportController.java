package com.tijara360.analytics.web;

import com.tijara360.analytics.dto.ReportAcceptedResponse;
import com.tijara360.analytics.dto.ReportDetailResponse;
import com.tijara360.analytics.dto.ReportRequest;
import com.tijara360.analytics.dto.ReportUpdateRequest;
import com.tijara360.analytics.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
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

import java.util.List;

/**
 * Report lifecycle endpoints: POST returns 202 Accepted while the report is
 * generated asynchronously; GET returns the report with its computed KPIs.
 * Full CRUD is completed by list, update and delete operations.
 */
@RestController
@RequestMapping("/reports")
@Tag(name = "Reports", description = "Automated statistical report generation and CRUD")
@SecurityRequirement(name = "bearerAuth")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    @Operation(summary = "List reports",
            description = "Returns all reports, optionally filtered by status and/or type.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = ReportDetailResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid status or type filter"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<List<ReportDetailResponse>> listReports(
            @Parameter(description = "PROCESSING, COMPLETED or FAILED")
            @RequestParam(name = "status", required = false) String status,
            @Parameter(description = "SUMMARY, SALES, KPI, INVENTORY or AUDIENCE")
            @RequestParam(name = "type", required = false) String type) {
        return ResponseEntity.ok(reportService.listReports(status, type));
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

    @PutMapping("/{id}")
    @Operation(summary = "Update a report",
            description = "Updates the report metadata (title, type, period, export format, status).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Report updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReportDetailResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Report not found")
    })
    public ResponseEntity<ReportDetailResponse> updateReport(
            @PathVariable("id") long id,
            @Valid @RequestBody ReportUpdateRequest request) {
        return ResponseEntity.ok(reportService.updateReport(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a report",
            description = "Deletes a report and its KPIs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Report deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Report not found")
    })
    public ResponseEntity<Void> deleteReport(@PathVariable("id") long id) {
        reportService.deleteReport(id);
        return ResponseEntity.noContent().build();
    }
}
