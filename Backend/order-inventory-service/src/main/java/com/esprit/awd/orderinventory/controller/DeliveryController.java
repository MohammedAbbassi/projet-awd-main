package com.esprit.awd.orderinventory.controller;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.model.DeliveryStatus;
import com.esprit.awd.orderinventory.service.DeliveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Livraisons", description = "Planification, mise a jour et suivi des livraisons")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping("/deliveries")
    @Operation(summary = "Creer une livraison (via orderId dans le corps de requete)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Livraison creee"),
            @ApiResponse(responseCode = "404", description = "Commande introuvable"),
            @ApiResponse(responseCode = "409", description = "Livraison deja existante ou commande annulee")
    })
    public ResponseEntity<DeliveryResponse> createDeliveryFromBody(@Valid @RequestBody CreateDeliveryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(deliveryService.createDelivery(request.getOrderId(), request));
    }

    @PostMapping("/orders/{orderId}/delivery")
    @Operation(summary = "Creer une livraison pour une commande")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Livraison creee"),
            @ApiResponse(responseCode = "404", description = "Commande introuvable"),
            @ApiResponse(responseCode = "409", description = "Livraison deja existante ou commande annulee")
    })
    public ResponseEntity<DeliveryResponse> createDelivery(@PathVariable Long orderId,
                                                           @Valid @RequestBody DeliveryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deliveryService.createDelivery(orderId, request));
    }

    @GetMapping("/orders/{orderId}/delivery")
    @Operation(summary = "Consulter la livraison d'une commande")
    public ResponseEntity<DeliveryResponse> getDeliveryByOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(deliveryService.getByOrderId(orderId));
    }

    @GetMapping("/deliveries/order/{orderId}")
    @Operation(summary = "Consulter la livraison associee a une commande")
    public ResponseEntity<DeliveryResponse> getDeliveryByOrderAlias(@PathVariable Long orderId) {
        return ResponseEntity.ok(deliveryService.getByOrderId(orderId));
    }

    @GetMapping("/deliveries")
    @Operation(summary = "Lister les livraisons")
    public ResponseEntity<PagedResponse<DeliveryResponse>> listDeliveries(
            @RequestParam(required = false) DeliveryStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(deliveryService.listDeliveries(status, page, size));
    }

    @GetMapping("/deliveries/{id}")
    @Operation(summary = "Consulter une livraison par identifiant")
    public ResponseEntity<DeliveryResponse> getDeliveryById(@PathVariable Long id) {
        return ResponseEntity.ok(deliveryService.getById(id));
    }

    @GetMapping("/deliveries/track/{trackingNumber}")
    @Operation(summary = "Suivre une livraison par numero de suivi")
    public ResponseEntity<DeliveryResponse> trackDelivery(@PathVariable String trackingNumber) {
        return ResponseEntity.ok(deliveryService.trackByNumber(trackingNumber));
    }

    @PatchMapping("/deliveries/{id}/status")
    @Operation(summary = "Mettre a jour le statut d'une livraison")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut de livraison mis a jour"),
            @ApiResponse(responseCode = "404", description = "Livraison introuvable"),
            @ApiResponse(responseCode = "409", description = "Transition de statut interdite")
    })
    public ResponseEntity<DeliveryResponse> updateDeliveryStatus(@PathVariable Long id,
                                                                 @Valid @RequestBody UpdateDeliveryStatusRequest request) {
        return ResponseEntity.ok(deliveryService.updateDeliveryStatus(id, request));
    }
}
