package com.tijara360.analytics.web;

import com.tijara360.analytics.dto.MetricRequest;
import com.tijara360.analytics.dto.MetricResponse;
import com.tijara360.analytics.service.MetricService;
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
 * CRUD endpoints for KPI metrics.
 */
@RestController
@RequestMapping("/metrics")
@Tag(name = "Metrics", description = "KPI metric CRUD")
@SecurityRequirement(name = "bearerAuth")
public class MetricController {

    private final MetricService metricService;

    public MetricController(MetricService metricService) {
        this.metricService = metricService;
    }

    @GetMapping
    @Operation(summary = "List metrics",
            description = "Returns all KPIs, optionally filtered by storeId or reportId.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = MetricResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<List<MetricResponse>> list(
            @Parameter(description = "Merchant store identifier")
            @RequestParam(name = "storeId", required = false) Long storeId,
            @Parameter(description = "Owning report identifier")
            @RequestParam(name = "reportId", required = false) Long reportId) {
        return ResponseEntity.ok(metricService.list(storeId, reportId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch a metric by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = MetricResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Metric not found")
    })
    public ResponseEntity<MetricResponse> get(@PathVariable("id") long id) {
        return ResponseEntity.ok(metricService.get(id));
    }

    @PostMapping
    @Operation(summary = "Create a metric")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Metric created",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = MetricResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<MetricResponse> create(@Valid @RequestBody MetricRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metricService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a metric")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Metric updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = MetricResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Metric not found")
    })
    public ResponseEntity<MetricResponse> update(
            @PathVariable("id") long id,
            @Valid @RequestBody MetricRequest request) {
        return ResponseEntity.ok(metricService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a metric")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Metric deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Metric not found")
    })
    public ResponseEntity<Void> delete(@PathVariable("id") long id) {
        metricService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
