package com.esprit.awd.marketing.controller;

import com.esprit.awd.marketing.dto.CampaignPatchRequest;
import com.esprit.awd.marketing.dto.CampaignRequest;
import com.esprit.awd.marketing.dto.CampaignResponse;
import com.esprit.awd.marketing.dto.CampaignStatusUpdateRequest;
import com.esprit.awd.marketing.dto.PageResponse;
import com.esprit.awd.marketing.entity.CampaignStatus;
import com.esprit.awd.marketing.service.CampaignService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping({"/api/v1/campaigns", "/api/marketing/campaigns"})
@Tag(name = "Campagnes Marketing", description = "Creation, consultation, mise a jour et suppression des campagnes marketing")
public class CampaignController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "name", "channel", "budget", "startDate", "endDate", "status", "createdAt", "updatedAt"
    );

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @PostMapping
    @Operation(summary = "Creer une campagne marketing", description = "Accepte {name, channel, goal} ou les champs complets (storeId, objective, budget, startDate, endDate, status)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Campagne creee"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "401", description = "Non authentifie")
    })
    public ResponseEntity<CampaignResponse> createCampaign(@Valid @RequestBody CampaignRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(campaignService.createCampaign(request));
    }

    @GetMapping
    @Operation(summary = "Lister les campagnes marketing", description = "Liste paginee filtrable par statut, canal, boutique et mot-cle")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste paginee retournee"),
            @ApiResponse(responseCode = "401", description = "Non authentifie")
    })
    public ResponseEntity<PageResponse<CampaignResponse>> getCampaigns(
            @RequestParam(required = false) CampaignStatus status,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {
        Pageable pageable = PaginationUtils.buildPageable(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "createdAt");
        return ResponseEntity.ok(campaignService.getCampaigns(status, channel, storeId, search, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une campagne par identifiant")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Campagne trouvee"),
            @ApiResponse(responseCode = "403", description = "Acces refuse"),
            @ApiResponse(responseCode = "404", description = "Campagne introuvable")
    })
    public ResponseEntity<CampaignResponse> getCampaignById(@PathVariable Long id) {
        return ResponseEntity.ok(campaignService.getCampaignById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre a jour entierement une campagne")
    public ResponseEntity<CampaignResponse> updateCampaign(@PathVariable Long id,
                                                           @Valid @RequestBody CampaignRequest request) {
        return ResponseEntity.ok(campaignService.updateCampaign(id, request));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Mettre a jour partiellement une campagne")
    public ResponseEntity<CampaignResponse> patchCampaign(@PathVariable Long id,
                                                          @Valid @RequestBody CampaignPatchRequest request) {
        return ResponseEntity.ok(campaignService.patchCampaign(id, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Mettre a jour le statut d'une campagne")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut mis a jour"),
            @ApiResponse(responseCode = "400", description = "Statut invalide"),
            @ApiResponse(responseCode = "409", description = "Transition de statut interdite")
    })
    public ResponseEntity<CampaignResponse> updateCampaignStatus(@PathVariable Long id,
                                                                 @Valid @RequestBody CampaignStatusUpdateRequest request) {
        return ResponseEntity.ok(campaignService.updateCampaignStatus(id, request.getStatus()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une campagne marketing (sans publications associees)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Campagne supprimee"),
            @ApiResponse(responseCode = "404", description = "Campagne introuvable"),
            @ApiResponse(responseCode = "409", description = "Campagne liee a des publications existantes")
    })
    public ResponseEntity<Void> deleteCampaign(@PathVariable Long id) {
        campaignService.deleteCampaign(id);
        return ResponseEntity.noContent().build();
    }
}
