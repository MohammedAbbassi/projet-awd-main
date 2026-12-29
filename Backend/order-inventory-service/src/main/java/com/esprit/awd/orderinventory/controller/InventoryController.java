package com.esprit.awd.orderinventory.controller;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.service.InventoryService;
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
@Tag(name = "Stocks & Inventaire", description = "Suivi des niveaux de stock, disponibilite, mouvements et alertes")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/inventory")
    @Operation(summary = "Initialiser le stock d'un produit")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Stock cree"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "403", description = "Acces refuse"),
            @ApiResponse(responseCode = "409", description = "Stock deja existant pour ce produit")
    })
    public ResponseEntity<InventoryResponse> createInventory(@Valid @RequestBody CreateInventoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.createInventory(request));
    }

    @GetMapping("/inventory")
    @Operation(summary = "Lister les stocks", description = "Retourne la liste paginee des niveaux de stock")
    public ResponseEntity<PagedResponse<InventoryResponse>> getInventory(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(inventoryService.getInventory(storeId, page, size));
    }

    @GetMapping("/inventory/low-stock")
    @Operation(summary = "Alertes de stock bas", description = "Liste les produits dont le stock disponible est inferieur ou egal au seuil minimum")
    public ResponseEntity<List<InventoryResponse>> getLowStockItems(@RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(inventoryService.getLowStockItems(storeId));
    }

    @GetMapping("/inventory/product/{productId}")
    @Operation(summary = "Consulter le stock par productId")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock trouve"),
            @ApiResponse(responseCode = "404", description = "Stock introuvable")
    })
    public ResponseEntity<InventoryResponse> getByProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(inventoryService.getByProductId(productId));
    }

    @GetMapping("/inventory/item/{id}")
    @Operation(summary = "Consulter un enregistrement de stock par son identifiant interne")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock trouve"),
            @ApiResponse(responseCode = "404", description = "Stock introuvable")
    })
    public ResponseEntity<InventoryResponse> getByInventoryId(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.getById(id));
    }

    @GetMapping("/inventory/{productId}")
    @Operation(summary = "Consulter le stock d'un produit (compatibilite productId)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock trouve"),
            @ApiResponse(responseCode = "404", description = "Stock introuvable")
    })
    public ResponseEntity<InventoryResponse> getByProductId(@PathVariable Long productId) {
        return ResponseEntity.ok(inventoryService.getByProductId(productId));
    }

    @GetMapping("/inventory/{productId}/availability")
    @Operation(summary = "Verifier la disponibilite en stock d'un produit")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Disponibilite verifiee"),
            @ApiResponse(responseCode = "400", description = "Quantite demandee invalide"),
            @ApiResponse(responseCode = "404", description = "Stock introuvable")
    })
    public ResponseEntity<StockAvailabilityResponse> checkAvailability(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int quantity) {
        return ResponseEntity.ok(inventoryService.checkAvailability(productId, quantity));
    }

    @PostMapping("/inventory/{productId}/movements")
    @Operation(summary = "Enregistrer un mouvement de stock", description = "Applique le mouvement (IN, OUT, RESERVATION, RELEASE, ADJUSTMENT) et enregistre l'historique")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mouvement enregistre"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "404", description = "Produit introuvable"),
            @ApiResponse(responseCode = "409", description = "Stock insuffisant ou reference dupliquee")
    })
    public ResponseEntity<StockMovementResponse> recordMovement(
            @PathVariable Long productId,
            @Valid @RequestBody RecordStockMovementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.recordMovement(productId, request));
    }

    @GetMapping("/inventory/{productId}/movements")
    @Operation(summary = "Historique des mouvements de stock d'un produit")
    public ResponseEntity<PagedResponse<StockMovementResponse>> getMovements(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(inventoryService.getMovementsByProduct(productId, page, size));
    }

    @GetMapping("/movements")
    @Operation(summary = "Historique global des mouvements de stock")
    public ResponseEntity<PagedResponse<StockMovementResponse>> getAllMovements(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(inventoryService.getAllMovements(page, size));
    }

    @PatchMapping("/inventory/{productId}")
    @Operation(summary = "Mettre a jour le stock d'un produit", description = "Definit le niveau de stock d'un produit et enregistre le mouvement")
    public ResponseEntity<InventoryResponse> patchStock(@PathVariable Long productId,
                                                        @Valid @RequestBody UpdateStockRequest request) {
        return ResponseEntity.ok(inventoryService.updateStock(productId, request));
    }

    @PostMapping("/inventory/{productId}/adjust")
    @Operation(summary = "Ajuster le stock d'un produit (+/-)")
    public ResponseEntity<InventoryResponse> adjustInventoryStock(@PathVariable Long productId,
                                                                  @Valid @RequestBody AdjustStockRequest request) {
        return ResponseEntity.ok(inventoryService.adjustStock(productId, request));
    }

    @PutMapping("/stock/{productId}")
    @Operation(summary = "Mettre a jour la quantite en stock", description = "Definit le niveau de stock d'un produit et enregistre le mouvement")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock mis a jour"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "404", description = "Produit introuvable")
    })
    public ResponseEntity<InventoryResponse> updateStock(@PathVariable Long productId,
                                                         @Valid @RequestBody UpdateStockRequest request) {
        return ResponseEntity.ok(inventoryService.updateStock(productId, request));
    }

    @PostMapping("/stock/{productId}/adjust")
    @Operation(summary = "Ajuster le stock (+/-)", description = "Ajoute ou retire une quantite relative et trace le mouvement")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock ajuste"),
            @ApiResponse(responseCode = "404", description = "Produit introuvable"),
            @ApiResponse(responseCode = "409", description = "Stock insuffisant pour un retrait")
    })
    public ResponseEntity<InventoryResponse> adjustStock(@PathVariable Long productId,
                                                         @Valid @RequestBody AdjustStockRequest request) {
        return ResponseEntity.ok(inventoryService.adjustStock(productId, request));
    }
}
