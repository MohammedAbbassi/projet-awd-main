package com.esprit.awd.orderinventory;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.model.DeliveryStatus;
import com.esprit.awd.orderinventory.model.Inventory;
import com.esprit.awd.orderinventory.model.MovementType;
import com.esprit.awd.orderinventory.model.OrderStatus;
import com.esprit.awd.orderinventory.repository.InventoryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OrderInventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        bearerToken = buildToken("seller@esprit.tn", List.of("ROLE_SELLER"), null, null);
    }

    private String buildToken(String email, List<String> roles, Long userId, List<Long> storeIds) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        var builder = Jwts.builder()
                .subject(email)
                .claim("roles", roles)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000));
        if (userId != null) {
            builder.claim("userId", userId);
        }
        if (storeIds != null) {
            builder.claim("storeIds", storeIds);
        }
        return "Bearer " + builder.signWith(key).compact();
    }

    @Test
    void shouldRejectUnauthenticatedRequestWith401AndPropagateCorrelationId() throws Exception {
        mockMvc.perform(get("/api/v1/orders").header("X-Correlation-Id", "corr-unauth-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Correlation-Id", "corr-unauth-1"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void shouldEnforceStoreOwnershipAndReturn403ForUnauthorizedStore() throws Exception {
        String scopedSeller = buildToken("scoped@esprit.tn", List.of("ROLE_SELLER"), 42L, List.of(10L));

        CreateInventoryRequest forbiddenInv = new CreateInventoryRequest();
        forbiddenInv.setProductId(501L);
        forbiddenInv.setStoreId(99L);
        forbiddenInv.setQuantityAvailable(10);
        forbiddenInv.setUnitPrice(new BigDecimal("25.00"));

        mockMvc.perform(post("/api/v1/inventory")
                        .header("Authorization", scopedSeller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forbiddenInv)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Un simple utilisateur ROLE_USER ne peut pas gerer les stocks
        String customerToken = buildToken("user@esprit.tn", List.of("ROLE_USER"), 5L, null);
        mockMvc.perform(post("/api/v1/inventory")
                        .header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forbiddenInv)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturn400OnInvalidDtoPayloads() throws Exception {
        CreateOrderRequest invalidOrder = new CreateOrderRequest();
        invalidOrder.setItems(List.of());

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidOrder)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.storeId").exists())
                .andExpect(jsonPath("$.validationErrors.items").exists());
    }

    @Test
    void shouldCreateOrderReserveStockAndRestoreOnCancelWithoutDoubleRelease() throws Exception {
        CreateInventoryRequest invReq = new CreateInventoryRequest();
        invReq.setProductId(100L);
        invReq.setStoreId(10L);
        invReq.setSku("SKU-TEST-100");
        invReq.setQuantityAvailable(10);
        invReq.setMinimumQuantity(4);
        invReq.setUnitPrice(new BigDecimal("50.00"));

        mockMvc.perform(post("/api/v1/inventory")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(100))
                .andExpect(jsonPath("$.quantityAvailable").value(10))
                .andExpect(jsonPath("$.quantityReserved").value(0))
                .andExpect(jsonPath("$.totalQuantity").value(10));

        // Verification explicite /product/{productId} & /availability
        mockMvc.perform(get("/api/v1/inventory/product/100")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(100));

        mockMvc.perform(get("/api/v1/inventory/100/availability")
                        .param("quantity", "7")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));

        CreateOrderRequest orderReq = new CreateOrderRequest();
        orderReq.setStoreId(10L);
        CustomerInfoDto customer = new CustomerInfoDto();
        customer.setId(5L);
        customer.setName("Sami Ben Ali");
        customer.setEmail("sami@esprit.tn");
        customer.setPhone("+21620000001");
        orderReq.setCustomer(customer);

        OrderItemRequest itemReq = new OrderItemRequest();
        itemReq.setProductId(100L);
        itemReq.setProductName("Casque Audio");
        itemReq.setQuantity(7);
        orderReq.setItems(List.of(itemReq));

        DeliveryRequest deliveryReq = new DeliveryRequest();
        deliveryReq.setAddress("12 Avenue Habib Bourguiba");
        deliveryReq.setCity("Tunis");
        deliveryReq.setCountry("Tunisie");
        deliveryReq.setCarrier("Aramex");
        orderReq.setDelivery(deliveryReq);

        MvcResult createResult = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(350.00))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.delivery.trackingNumber", startsWith("TRK-")))
                .andExpect(jsonPath("$.delivery.shippingAddress").value("12 Avenue Habib Bourguiba"))
                .andReturn();

        JsonNode createdOrder = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long orderId = createdOrder.get("orderId").asLong();
        String trackingNumber = createdOrder.get("delivery").get("trackingNumber").asText();

        // Stock disponible=3, reserve=7, total=10 => lowStock=true
        mockMvc.perform(get("/api/v1/inventory/100")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityAvailable").value(3))
                .andExpect(jsonPath("$.quantityReserved").value(7))
                .andExpect(jsonPath("$.totalQuantity").value(10))
                .andExpect(jsonPath("$.lowStock").value(true));

        mockMvc.perform(get("/api/v1/inventory/low-stock")
                        .param("storeId", "10")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].productId", hasItem(100)));

        // Stock insuffisant => 409 Conflict
        OrderItemRequest tooMany = new OrderItemRequest();
        tooMany.setProductId(100L);
        tooMany.setQuantity(5);
        tooMany.setUnitPrice(new BigDecimal("50.00"));
        CreateOrderRequest failReq = new CreateOrderRequest();
        failReq.setStoreId(10L);
        failReq.setItems(List.of(tooMany));

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(failReq)))
                .andExpect(status().isConflict());

        // Mettre a jour les infos de la commande via PATCH /api/v1/orders/{id}
        UpdateOrderRequest updateOrderReq = new UpdateOrderRequest();
        updateOrderReq.setNotes("Livrer apres 16h");
        mockMvc.perform(patch("/api/v1/orders/{id}", orderId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateOrderReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").value("Livrer apres 16h"));

        // Suivi livraison
        mockMvc.perform(get("/api/v1/deliveries/track/{trackingNumber}", trackingNumber)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId));

        // Annuler la commande => stock retabli a 10, reserve=0
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", orderId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Double annulation rejetee => 409 et stock inchange
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", orderId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/inventory/100")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityAvailable").value(10))
                .andExpect(jsonPath("$.quantityReserved").value(0));

        // Historique des mouvements (IN, RESERVATION, RELEASE)
        mockMvc.perform(get("/api/v1/inventory/100/movements")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void shouldManageOrderItemsAndEnforceStateTransitionsAndOptimisticLock() throws Exception {
        CreateInventoryRequest invA = new CreateInventoryRequest();
        invA.setProductId(301L);
        invA.setStoreId(30L);
        invA.setQuantityAvailable(10);
        invA.setMinimumQuantity(2);
        invA.setUnitPrice(new BigDecimal("20.00"));

        CreateInventoryRequest invB = new CreateInventoryRequest();
        invB.setProductId(302L);
        invB.setStoreId(30L);
        invB.setQuantityAvailable(8);
        invB.setMinimumQuantity(2);
        invB.setUnitPrice(new BigDecimal("35.00"));

        mockMvc.perform(post("/api/v1/inventory")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invA)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/inventory")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invB)))
                .andExpect(status().isCreated());

        // Verifier le verrouillage optimiste @Version sur Inventory
        Inventory copy1 = inventoryRepository.findByProductId(301L).orElseThrow();
        Inventory copy2 = inventoryRepository.findByProductId(301L).orElseThrow();
        copy1.incrementStock(1);
        inventoryRepository.saveAndFlush(copy1);
        copy2.incrementStock(2);
        assertThatThrownBy(() -> inventoryRepository.saveAndFlush(copy2))
                .isInstanceOf(OptimisticLockingFailureException.class);

        OrderItemRequest itemA = new OrderItemRequest();
        itemA.setProductId(301L);
        itemA.setProductName("Article 301");
        itemA.setQuantity(2);

        CreateOrderRequest orderReq = new CreateOrderRequest();
        orderReq.setStoreId(30L);
        orderReq.setCustomerId(11L);
        orderReq.setItems(List.of(itemA));

        MvcResult createRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(40.00))
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long orderId = created.get("orderId").asLong();
        long itemAId = created.get("items").get(0).get("id").asLong();

        // Suppression du dernier article interdite (1..* UML)
        mockMvc.perform(delete("/api/v1/orders/{orderId}/items/{itemId}", orderId, itemAId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isConflict());

        // Ajout d'un second article
        OrderItemRequest itemB = new OrderItemRequest();
        itemB.setProductId(302L);
        itemB.setProductName("Article 302");
        itemB.setQuantity(2);

        MvcResult addRes = mockMvc.perform(post("/api/v1/orders/{orderId}/items", orderId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemB)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(110.00))
                .andReturn();

        long itemBId = objectMapper.readTree(addRes.getResponse().getContentAsString())
                .get("items").get(1).get("id").asLong();

        // Modifier la quantite 2 -> 5
        UpdateOrderItemQuantityRequest qtyReq = new UpdateOrderItemQuantityRequest();
        qtyReq.setQuantity(5);
        mockMvc.perform(patch("/api/v1/orders/{orderId}/items/{itemId}", orderId, itemAId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(qtyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(170.00));

        // Supprimer l'article 302
        mockMvc.perform(delete("/api/v1/orders/{orderId}/items/{itemId}", orderId, itemBId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(100.00));

        // Mouvement explicite IN +5 sur 302
        RecordStockMovementRequest moveReq = new RecordStockMovementRequest();
        moveReq.setMovementType(MovementType.IN);
        moveReq.setQuantity(5);
        moveReq.setReason("Reception colis");
        moveReq.setReferenceId("REC-01");

        mockMvc.perform(post("/api/v1/inventory/302/movements")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(moveReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.newQuantity").value(13));
    }

    @Test
    void shouldUpdateStockOrderAndDeliveryViaAllContractRoutes() throws Exception {
        CreateInventoryRequest invReq = new CreateInventoryRequest();
        invReq.setProductId(200L);
        invReq.setStoreId(20L);
        invReq.setQuantityAvailable(15);
        invReq.setMinimumQuantity(3);
        invReq.setUnitPrice(new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/inventory")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isCreated());

        UpdateStockRequest stockReq = new UpdateStockRequest();
        stockReq.setQuantity(30);
        stockReq.setReason("Arrivage fournisseur");
        mockMvc.perform(patch("/api/v1/inventory/200")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stockReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityAvailable").value(30));

        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(200L);
        item.setQuantity(2);
        CreateOrderRequest orderReq = new CreateOrderRequest();
        orderReq.setStoreId(20L);
        orderReq.setCustomerId(99L);
        orderReq.setItems(List.of(item));

        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andReturn();

        long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("orderId").asLong();

        UpdateOrderStatusRequest statusReq = new UpdateOrderStatusRequest();
        statusReq.setStatus(OrderStatus.CONFIRMED);
        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Creer livraison via POST /api/v1/deliveries
        CreateDeliveryRequest deliveryReq = new CreateDeliveryRequest();
        deliveryReq.setOrderId(orderId);
        deliveryReq.setAddress("Rue de Marseille");
        deliveryReq.setCity("Sousse");

        MvcResult deliveryRes = mockMvc.perform(post("/api/v1/deliveries")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deliveryReq)))
                .andExpect(status().isCreated())
                .andReturn();

        long deliveryId = objectMapper.readTree(deliveryRes.getResponse().getContentAsString()).get("id").asLong();

        // Consulter via GET /api/v1/deliveries/order/{orderId}
        mockMvc.perform(get("/api/v1/deliveries/order/{orderId}", orderId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(deliveryId));

        // Passer la livraison a DELIVERED => finalise le stock reserve (2 -> 0) et passe la commande a DELIVERED
        UpdateDeliveryStatusRequest delStatusReq = new UpdateDeliveryStatusRequest();
        delStatusReq.setStatus(DeliveryStatus.DELIVERED);
        mockMvc.perform(patch("/api/v1/deliveries/{id}/status", deliveryId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(delStatusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.deliveredAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/inventory/200")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityAvailable").value(28))
                .andExpect(jsonPath("$.quantityReserved").value(0));

        mockMvc.perform(get("/api/v1/orders/{id}", orderId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));
    }
}
