package com.esprit.awd.marketing.controller;

import com.esprit.awd.marketing.dto.SocialAccountRequest;
import com.esprit.awd.marketing.dto.SocialAccountResponse;
import com.esprit.awd.marketing.entity.SocialPlatform;
import com.esprit.awd.marketing.service.SocialAccountService;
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
@RequestMapping({"/api/v1/social-accounts", "/api/marketing/social-accounts"})
@Tag(name = "Comptes Reseaux Sociaux", description = "Enregistrement, mise a jour, connexion et deconnexion des canaux sociaux")
public class SocialAccountController {

    private final SocialAccountService socialAccountService;

    public SocialAccountController(SocialAccountService socialAccountService) {
        this.socialAccountService = socialAccountService;
    }

    @PostMapping({"", "/connect"})
    @Operation(summary = "Enregistrer / connecter un compte de reseau social")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compte connecte"),
            @ApiResponse(responseCode = "400", description = "Plateforme ou donnees invalides"),
            @ApiResponse(responseCode = "409", description = "Compte deja enregistre")
    })
    public ResponseEntity<SocialAccountResponse> connectAccount(@Valid @RequestBody SocialAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(socialAccountService.connectAccount(request));
    }

    @GetMapping
    @Operation(summary = "Lister mes comptes sociaux", description = "Filtrable par plateforme et statut de connexion")
    public ResponseEntity<List<SocialAccountResponse>> getSocialAccounts(
            @RequestParam(required = false) SocialPlatform platform,
            @RequestParam(required = false) Boolean connected) {
        return ResponseEntity.ok(socialAccountService.getMySocialAccounts(platform, connected));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un compte social par identifiant")
    public ResponseEntity<SocialAccountResponse> getSocialAccountById(@PathVariable Long id) {
        return ResponseEntity.ok(socialAccountService.getSocialAccountById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre a jour les informations d'un compte social")
    public ResponseEntity<SocialAccountResponse> updateAccount(@PathVariable Long id,
                                                               @Valid @RequestBody SocialAccountRequest request) {
        return ResponseEntity.ok(socialAccountService.updateAccount(id, request));
    }

    @PatchMapping("/{id}/connect")
    @Operation(summary = "Reconnecter un compte social")
    public ResponseEntity<SocialAccountResponse> reconnectAccount(@PathVariable Long id) {
        return ResponseEntity.ok(socialAccountService.reconnectAccount(id));
    }

    @PatchMapping("/{id}/disconnect")
    @Operation(summary = "Deconnecter un compte social")
    public ResponseEntity<SocialAccountResponse> disconnectAccount(@PathVariable Long id) {
        return ResponseEntity.ok(socialAccountService.disconnectAccount(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un compte social non utilise")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Compte supprime"),
            @ApiResponse(responseCode = "409", description = "Compte associe a des publications existantes")
    })
    public ResponseEntity<Void> deleteSocialAccount(@PathVariable Long id) {
        socialAccountService.deleteSocialAccount(id);
        return ResponseEntity.noContent().build();
    }
}
