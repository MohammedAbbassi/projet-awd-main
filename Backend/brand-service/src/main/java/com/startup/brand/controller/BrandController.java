package com.startup.brand.controller;

import com.startup.brand.dto.BrandIdentityKitDto;
import com.startup.brand.dto.CreateAssetRequest;
import com.startup.brand.dto.CreateBrandRequest;
import com.startup.brand.entity.Brand;
import com.startup.brand.entity.BrandAsset;
import com.startup.brand.service.BrandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/brands")
@Tag(name = "Brands", description = "Gestion de l'identite de marque, chartes graphiques et ressources visuelles")
public class BrandController {

    private final BrandService brandService;

    public BrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    @Operation(summary = "Lister toutes les marques", description = "Permet de filtrer par projectId ou ownerEmail")
    @ApiResponse(responseCode = "200", description = "Liste retournee")
    @GetMapping
    public List<Brand> getBrands(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) String ownerEmail) {
        return brandService.findAll(projectId, ownerEmail);
    }

    @Operation(summary = "Obtenir une marque par ID")
    @ApiResponse(responseCode = "200", description = "Marque trouvee")
    @ApiResponse(responseCode = "404", description = "Marque non trouvee")
    @GetMapping("/{id}")
    public ResponseEntity<Brand> getBrandById(@PathVariable Long id) {
        return brandService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Creer une nouvelle identite de marque")
    @ApiResponse(responseCode = "201", description = "Marque creee avec succes")
    @PostMapping
    public ResponseEntity<Brand> createBrand(@Valid @RequestBody CreateBrandRequest request) {
        Brand created = brandService.createBrand(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Mettre a jour une identite de marque existante")
    @ApiResponse(responseCode = "200", description = "Marque mise a jour")
    @ApiResponse(responseCode = "404", description = "Marque non trouvee")
    @PutMapping("/{id}")
    public ResponseEntity<Brand> updateBrand(@PathVariable Long id, @RequestBody CreateBrandRequest request) {
        return brandService.updateBrand(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Supprimer une marque")
    @ApiResponse(responseCode = "204", description = "Marque supprimee")
    @ApiResponse(responseCode = "404", description = "Marque non trouvee")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBrand(@PathVariable Long id) {
        if (brandService.deleteBrand(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @Operation(summary = "Exporter le Brand Identity Kit complet (couleurs, polices, assets)")
    @ApiResponse(responseCode = "200", description = "Brand Kit genere")
    @ApiResponse(responseCode = "404", description = "Marque introuvable")
    @GetMapping("/{id}/identity-kit")
    public ResponseEntity<BrandIdentityKitDto> getIdentityKit(@PathVariable Long id) {
        return brandService.getIdentityKit(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Ajouter un fichier ou element visuel a la marque (logo, banniere, favicon)")
    @ApiResponse(responseCode = "201", description = "Ressource visuelle ajoutee")
    @ApiResponse(responseCode = "404", description = "Marque non trouvee")
    @PostMapping("/{id}/assets")
    public ResponseEntity<BrandAsset> addAsset(
            @PathVariable Long id,
            @Valid @RequestBody CreateAssetRequest request) {
        return brandService.addAsset(id, request)
                .map(asset -> ResponseEntity.status(HttpStatus.CREATED).body(asset))
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Lister les ressources visuelles d'une marque")
    @ApiResponse(responseCode = "200", description = "Assets recuperes")
    @GetMapping("/{id}/assets")
    public List<BrandAsset> getAssets(@PathVariable Long id) {
        return brandService.getAssets(id);
    }

    @Operation(summary = "Supprimer un asset visuel par ID")
    @ApiResponse(responseCode = "204", description = "Asset supprime")
    @ApiResponse(responseCode = "404", description = "Asset introuvable")
    @DeleteMapping("/assets/{assetId}")
    public ResponseEntity<Void> deleteAsset(@PathVariable Long assetId) {
        if (brandService.deleteAsset(assetId)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @Operation(summary = "Suggestions de palettes de couleurs pour l'Afrique du Nord (Tunisie, Maroc, Algerie)")
    @ApiResponse(responseCode = "200", description = "Palettes suggerees")
    @GetMapping("/palettes/suggestions")
    public List<Map<String, Object>> getPaletteSuggestions() {
        return List.of(
                Map.of(
                        "name", "Carthage Deep Blue & Gold",
                        "primary", "#1D3557",
                        "secondary", "#457B9D",
                        "accent", "#E63946",
                        "background", "#F1FAEE",
                        "description", "Inspiree de la mer Mediterranee et du patrimoine tunisien"
                ),
                Map.of(
                        "name", "Marrakech Terracotta & Olive",
                        "primary", "#C85A32",
                        "secondary", "#E29578",
                        "accent", "#83C5BE",
                        "background", "#FFDDD2",
                        "description", "Chaleur de l'artisanat et des tons terre cuite"
                ),
                Map.of(
                        "name", "Atlas Modern Tech",
                        "primary", "#0F172A",
                        "secondary", "#2563EB",
                        "accent", "#38BDF8",
                        "background", "#F8FAFC",
                        "description", "Palette SaaS epuree et haute performance"
                )
        );
    }
}
