package com.esprit.awd.marketing.controller;

import com.esprit.awd.marketing.dto.ContentPatchRequest;
import com.esprit.awd.marketing.dto.ContentRequest;
import com.esprit.awd.marketing.dto.ContentResponse;
import com.esprit.awd.marketing.dto.PageResponse;
import com.esprit.awd.marketing.entity.ContentType;
import com.esprit.awd.marketing.service.MarketingContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping({"/api/v1", "/api/marketing"})
@Tag(name = "Contenus Marketing", description = "Creation, edition et gestion des contenus associes aux campagnes")
public class MarketingContentController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "title", "contentType", "createdAt", "updatedAt"
    );

    private final MarketingContentService contentService;

    public MarketingContentController(MarketingContentService contentService) {
        this.contentService = contentService;
    }

    @PostMapping("/campaigns/{campaignId}/contents")
    @Operation(summary = "Creer un contenu marketing dans une campagne")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Contenu cree"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "404", description = "Campagne introuvable")
    })
    public ResponseEntity<ContentResponse> createContent(@PathVariable Long campaignId,
                                                         @Valid @RequestBody ContentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contentService.createContent(campaignId, request));
    }

    @GetMapping("/campaigns/{campaignId}/contents")
    @Operation(summary = "Lister les contenus d'une campagne")
    public ResponseEntity<List<ContentResponse>> getContentsByCampaign(@PathVariable Long campaignId) {
        return ResponseEntity.ok(contentService.getContentsByCampaign(campaignId));
    }

    @GetMapping("/contents")
    @Operation(summary = "Lister tous mes contenus marketing (pagines et filtrables)")
    public ResponseEntity<PageResponse<ContentResponse>> getMyContents(
            @RequestParam(required = false) Long campaignId,
            @RequestParam(required = false) ContentType contentType,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {
        Pageable pageable = PaginationUtils.buildPageable(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "createdAt");
        return ResponseEntity.ok(contentService.getMyContents(campaignId, contentType, search, pageable));
    }

    @GetMapping("/contents/{id}")
    @Operation(summary = "Consulter un contenu par identifiant")
    public ResponseEntity<ContentResponse> getContentById(@PathVariable Long id) {
        return ResponseEntity.ok(contentService.getContentById(id));
    }

    @PutMapping("/contents/{id}")
    @Operation(summary = "Modifier entierement un contenu marketing")
    public ResponseEntity<ContentResponse> editContent(@PathVariable Long id,
                                                       @Valid @RequestBody ContentRequest request) {
        return ResponseEntity.ok(contentService.editContent(id, request));
    }

    @PatchMapping("/contents/{id}")
    @Operation(summary = "Modifier partiellement un contenu marketing")
    public ResponseEntity<ContentResponse> patchContent(@PathVariable Long id,
                                                        @Valid @RequestBody ContentPatchRequest request) {
        return ResponseEntity.ok(contentService.patchContent(id, request));
    }

    @DeleteMapping("/contents/{id}")
    @Operation(summary = "Supprimer un contenu marketing non reference par des publications")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Contenu supprime"),
            @ApiResponse(responseCode = "409", description = "Contenu reference par des publications existantes")
    })
    public ResponseEntity<Void> deleteContent(@PathVariable Long id) {
        contentService.deleteContent(id);
        return ResponseEntity.noContent().build();
    }
}
