package com.esprit.awd.marketing.controller;

import com.esprit.awd.marketing.dto.PageResponse;
import com.esprit.awd.marketing.dto.PublicationResponse;
import com.esprit.awd.marketing.dto.SchedulePublicationRequest;
import com.esprit.awd.marketing.dto.UpdatePublicationRequest;
import com.esprit.awd.marketing.entity.PublicationStatus;
import com.esprit.awd.marketing.entity.SocialPlatform;
import com.esprit.awd.marketing.service.ScheduledPublicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping({"/api/v1", "/api/marketing"})
@Tag(name = "Publications Planifiees", description = "Planification, calendrier editorial, publication et annulation des posts sociaux")
public class PublicationController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "scheduledDate", "publishedAt", "status", "createdAt", "updatedAt"
    );

    private final ScheduledPublicationService publicationService;

    public PublicationController(ScheduledPublicationService publicationService) {
        this.publicationService = publicationService;
    }

    @PostMapping("/campaigns/{campaignId}/posts")
    @Operation(summary = "Planifier une publication dans une campagne",
            description = "Accepte {content, platform, publishAt} (Slide 24) ou {contentId, socialAccountId, scheduledDate} (UML)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Publication planifiee"),
            @ApiResponse(responseCode = "400", description = "Requete invalide"),
            @ApiResponse(responseCode = "404", description = "Campagne, contenu ou compte social introuvable")
    })
    public ResponseEntity<PublicationResponse> scheduleCampaignPost(@PathVariable Long campaignId,
                                                                    @Valid @RequestBody SchedulePublicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(publicationService.scheduleUnderCampaign(campaignId, request));
    }

    @GetMapping("/campaigns/{campaignId}/posts")
    @Operation(summary = "Lister les publications d'une campagne")
    public ResponseEntity<List<PublicationResponse>> getCampaignPosts(@PathVariable Long campaignId) {
        return ResponseEntity.ok(publicationService.getCampaignPosts(campaignId));
    }

    @PostMapping("/publications")
    @Operation(summary = "Planifier une publication (avec campaignId dans le corps)")
    public ResponseEntity<PublicationResponse> schedulePublication(@Valid @RequestBody SchedulePublicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(publicationService.schedulePublication(request));
    }

    @GetMapping({"/publications", "/posts"})
    @Operation(summary = "Consulter le calendrier editorial", description = "Liste paginee filtrable par campagne, statut, plateforme et plage de dates")
    public ResponseEntity<PageResponse<PublicationResponse>> getEditorialCalendar(
            @RequestParam(required = false) Long campaignId,
            @RequestParam(required = false) PublicationStatus status,
            @RequestParam(required = false) SocialPlatform platform,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "scheduledDate") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        Pageable pageable = PaginationUtils.buildPageable(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "scheduledDate");
        return ResponseEntity.ok(publicationService.getPublications(campaignId, status, platform, from, to, pageable));
    }

    @GetMapping({"/publications/{id}", "/posts/{id}"})
    @Operation(summary = "Consulter une publication par identifiant")
    public ResponseEntity<PublicationResponse> getPublicationById(@PathVariable Long id) {
        return ResponseEntity.ok(publicationService.getPublicationById(id));
    }

    @RequestMapping(value = {"/publications/{id}", "/posts/{id}"}, method = {RequestMethod.PUT, RequestMethod.PATCH})
    @Operation(summary = "Replanifier ou modifier une publication")
    public ResponseEntity<PublicationResponse> updatePublication(@PathVariable Long id,
                                                               @Valid @RequestBody UpdatePublicationRequest request) {
        return ResponseEntity.ok(publicationService.updatePublication(id, request));
    }

    @RequestMapping(value = {"/publications/{id}/publish", "/posts/{id}/publish"}, method = {RequestMethod.POST, RequestMethod.PATCH})
    @Operation(summary = "Publier une publication et emettre l'evenement PostPublished si l'integration reussit")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tentative de diffusion executee (PUBLISHED si succes, FAILED si connecteur externe indisponible)"),
            @ApiResponse(responseCode = "409", description = "Conflit d'etat ou compte social deconnecte")
    })
    public ResponseEntity<PublicationResponse> publishPublication(@PathVariable Long id) {
        return ResponseEntity.ok(publicationService.publishPublication(id));
    }

    @PatchMapping({"/publications/{id}/cancel", "/posts/{id}/cancel"})
    @Operation(summary = "Annuler une publication planifiee")
    public ResponseEntity<PublicationResponse> cancelPublication(@PathVariable Long id) {
        return ResponseEntity.ok(publicationService.cancelPublication(id));
    }

    @DeleteMapping({"/posts/{id}", "/publications/{id}"})
    @Operation(summary = "Supprimer une publication")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Publication supprimee"),
            @ApiResponse(responseCode = "404", description = "Publication introuvable")
    })
    public ResponseEntity<Void> deletePublication(@PathVariable Long id) {
        publicationService.deletePublication(id);
        return ResponseEntity.noContent().build();
    }
}
