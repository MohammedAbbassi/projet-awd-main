package com.esprit.awd.orderinventory.controller;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.model.OrderStatus;
import com.esprit.awd.orderinventory.service.OrderService;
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
@RequestMapping("/api/v1/orders")
@Tag(name = "Commandes", description = "Creation, suivi, articles et cycle de vie des commandes")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @Operation(summary = "Creer une commande", description = "Reserve le stock, calcule le total et publie OrderCreated via Outbox/RabbitMQ")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Commande creee avec succes"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "401", description = "Non authentifie"),
            @ApiResponse(responseCode = "403", description = "Acces refuse a la boutique"),
            @ApiResponse(responseCode = "404", description = "Produit absent du stock"),
            @ApiResponse(responseCode = "409", description = "Stock insuffisant")
    })
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(request));
    }

    @GetMapping
    @Operation(summary = "Lister les commandes", description = "Retourne la liste paginee des commandes filtree par boutique, statut ou client")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste paginee retournee"),
            @ApiResponse(responseCode = "401", description = "Non authentifie"),
            @ApiResponse(responseCode = "403", description = "Acces refuse a la boutique")
    })
    public ResponseEntity<PagedResponse<OrderResponse>> getOrders(
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(orderService.getOrders(storeId, status, customerId, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une commande par identifiant")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Commande trouvee"),
            @ApiResponse(responseCode = "403", description = "Acces refuse"),
            @ApiResponse(responseCode = "404", description = "Commande introuvable")
    })
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Mettre a jour les informations d'une commande modifiable", description = "Met a jour les coordonnees client ou notes tant que la commande est PENDING ou CONFIRMED")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Commande mise a jour"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "404", description = "Commande introuvable"),
            @ApiResponse(responseCode = "409", description = "Commande non modifiable dans son statut actuel")
    })
    public ResponseEntity<OrderResponse> updateOrder(@PathVariable Long id,
                                                     @Valid @RequestBody UpdateOrderRequest request) {
        return ResponseEntity.ok(orderService.updateOrder(id, request));
    }

    @GetMapping("/{orderId}/items")
    @Operation(summary = "Lister les articles d'une commande")
    public ResponseEntity<List<OrderItemResponse>> getOrderItems(@PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getOrderItems(orderId));
    }

    @PostMapping("/{orderId}/items")
    @Operation(summary = "Ajouter un article a une commande modifiable", description = "Reserve le stock et recalcule le total")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Article ajoute"),
            @ApiResponse(responseCode = "404", description = "Commande ou produit introuvable"),
            @ApiResponse(responseCode = "409", description = "Stock insuffisant ou commande non modifiable")
    })
    public ResponseEntity<OrderResponse> addOrderItem(@PathVariable Long orderId,
                                                      @Valid @RequestBody OrderItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.addOrderItem(orderId, request));
    }

    @PatchMapping("/{orderId}/items/{itemId}")
    @Operation(summary = "Modifier la quantite d'un article de commande", description = "Ajuste le stock et recalcule le total")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Quantite mise a jour"),
            @ApiResponse(responseCode = "404", description = "Commande ou article introuvable"),
            @ApiResponse(responseCode = "409", description = "Stock insuffisant ou commande non modifiable")
    })
    public ResponseEntity<OrderResponse> updateOrderItemQuantity(
            @PathVariable Long orderId,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateOrderItemQuantityRequest request) {
        return ResponseEntity.ok(orderService.updateOrderItemQuantity(orderId, itemId, request.getQuantity()));
    }

    @DeleteMapping("/{orderId}/items/{itemId}")
    @Operation(summary = "Retirer un article d'une commande modifiable", description = "Libere le stock et recalcule le total (minimum 1 article conserve)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Article retire"),
            @ApiResponse(responseCode = "404", description = "Commande ou article introuvable"),
            @ApiResponse(responseCode = "409", description = "Dernier article ou commande non modifiable")
    })
    public ResponseEntity<OrderResponse> removeOrderItem(@PathVariable Long orderId,
                                                         @PathVariable Long itemId) {
        return ResponseEntity.ok(orderService.removeOrderItem(orderId, itemId));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Mettre a jour le statut d'une commande", description = "Valide la transition de statut et libere le stock en cas d'annulation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut mis a jour"),
            @ApiResponse(responseCode = "400", description = "Statut invalide"),
            @ApiResponse(responseCode = "404", description = "Commande introuvable"),
            @ApiResponse(responseCode = "409", description = "Transition de statut interdite")
    })
    public ResponseEntity<OrderResponse> updateStatus(@PathVariable Long id,
                                                      @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(orderService.updateOrderStatus(id, request.getStatus()));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Annuler une commande", description = "Annule la commande et restitue les quantites au stock")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Commande annulee"),
            @ApiResponse(responseCode = "404", description = "Commande introuvable"),
            @ApiResponse(responseCode = "409", description = "Commande deja livree ou annulee")
    })
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.cancelOrder(id));
    }
}
