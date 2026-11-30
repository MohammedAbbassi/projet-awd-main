package com.esprit.awd.marketing.controller;

import com.esprit.awd.marketing.dto.CampaignPerformanceResponse;
import com.esprit.awd.marketing.dto.MarketingPerformanceOverviewResponse;
import com.esprit.awd.marketing.dto.PerformanceMetricRequest;
import com.esprit.awd.marketing.dto.PerformanceMetricResponse;
import com.esprit.awd.marketing.service.PerformanceMetricService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Suivi des Performances", description = "Collecte des metriques sociales (reach, likes, comments, shares, engagementRate) et tableaux de bord")
public class PerformanceController {

    private final PerformanceMetricService metricService;

    public PerformanceController(PerformanceMetricService metricService) {
        this.metricService = metricService;
    }

    @PostMapping({"/publications/{publicationId}/metrics", "/posts/{publicationId}/metrics"})
    @Operation(summary = "Enregistrer les performances d'une publication", description = "Calcule automatiquement le taux d'engagement ((likes + comments + shares) / reach * 100)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Metrique enregistree"),
            @ApiResponse(responseCode = "400", description = "Valeurs negatives ou invalides"),
            @ApiResponse(responseCode = "404", description = "Publication introuvable")
    })
    public ResponseEntity<PerformanceMetricResponse> recordMetrics(@PathVariable Long publicationId,
                                                                   @Valid @RequestBody PerformanceMetricRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metricService.recordMetrics(publicationId, request));
    }

    @GetMapping({"/publications/{publicationId}/metrics", "/posts/{publicationId}/metrics"})
    @Operation(summary = "Consulter l'historique des metriques d'une publication")
    public ResponseEntity<List<PerformanceMetricResponse>> getMetricsByPublication(@PathVariable Long publicationId) {
        return ResponseEntity.ok(metricService.getMetricsByPublication(publicationId));
    }

    @PutMapping("/metrics/{metricId}")
    @Operation(summary = "Mettre a jour une metrique et recalculer l'engagement")
    public ResponseEntity<PerformanceMetricResponse> updateMetrics(@PathVariable Long metricId,
                                                                   @Valid @RequestBody PerformanceMetricRequest request) {
        return ResponseEntity.ok(metricService.updateMetrics(metricId, request));
    }

    @GetMapping("/campaigns/{campaignId}/performance")
    @Operation(summary = "Consulter les performances agregees d'une campagne par reseau social")
    public ResponseEntity<CampaignPerformanceResponse> getCampaignPerformance(@PathVariable Long campaignId) {
        return ResponseEntity.ok(metricService.getCampaignPerformance(campaignId));
    }

    @GetMapping("/performance/overview")
    @Operation(summary = "Tableau de bord global des performances marketing sur les reseaux sociaux")
    public ResponseEntity<MarketingPerformanceOverviewResponse> getGlobalOverview() {
        return ResponseEntity.ok(metricService.getGlobalOverview());
    }
}
