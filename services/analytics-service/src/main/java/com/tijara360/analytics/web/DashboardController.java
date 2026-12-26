package com.tijara360.analytics.web;

import com.tijara360.analytics.dto.DashboardEntityResponse;
import com.tijara360.analytics.dto.DashboardRequest;
import com.tijara360.analytics.service.DashboardService;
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
 * CRUD endpoints for persisted dashboard configurations.
 */
@RestController
@RequestMapping("/dashboards")
@Tag(name = "Dashboards", description = "Dashboard configuration CRUD")
@SecurityRequirement(name = "bearerAuth")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @Operation(summary = "List dashboards",
            description = "Returns all dashboards, optionally filtered by storeId.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = DashboardEntityResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<List<DashboardEntityResponse>> list(
            @Parameter(description = "Merchant store identifier")
            @RequestParam(name = "storeId", required = false) Long storeId) {
        return ResponseEntity.ok(dashboardService.list(storeId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch a dashboard by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = DashboardEntityResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Dashboard not found")
    })
    public ResponseEntity<DashboardEntityResponse> get(@PathVariable("id") long id) {
        return ResponseEntity.ok(dashboardService.get(id));
    }

    @PostMapping
    @Operation(summary = "Create a dashboard")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Dashboard created",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = DashboardEntityResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<DashboardEntityResponse> create(
            @Valid @RequestBody DashboardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(dashboardService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a dashboard")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Dashboard updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = DashboardEntityResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Dashboard not found")
    })
    public ResponseEntity<DashboardEntityResponse> update(
            @PathVariable("id") long id,
            @Valid @RequestBody DashboardRequest request) {
        return ResponseEntity.ok(dashboardService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a dashboard")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Dashboard deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Dashboard not found")
    })
    public ResponseEntity<Void> delete(@PathVariable("id") long id) {
        dashboardService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
