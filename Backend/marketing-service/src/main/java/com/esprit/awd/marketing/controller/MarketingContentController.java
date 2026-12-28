package com.esprit.awd.marketing.controller;

import com.esprit.awd.marketing.dto.ContentRequest;
import com.esprit.awd.marketing.dto.ContentResponse;
import com.esprit.awd.marketing.service.MarketingContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Contenus Marketing", description = "Creation, edition et gestion des contenus associes aux campagnes")
public class MarketingContentController {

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
    @Operation(summary = "Lister tous mes contenus marketing (pagines)")
    public ResponseEntity<Page<ContentResponse>> getMyContents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(contentService.getMyContents(
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by("createdAt").descending())));
    }

    @GetMapping("/contents/{id}")
    @Operation(summary = "Consulter un contenu par identifiant")
    public ResponseEntity<ContentResponse> getContentById(@PathVariable Long id) {
        return ResponseEntity.ok(contentService.getContentById(id));
    }

    @PutMapping("/contents/{id}")
    @Operation(summary = "Modifier un contenu marketing")
    public ResponseEntity<ContentResponse> editContent(@PathVariable Long id,
                                                       @Valid @RequestBody ContentRequest request) {
        return ResponseEntity.ok(contentService.editContent(id, request));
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
