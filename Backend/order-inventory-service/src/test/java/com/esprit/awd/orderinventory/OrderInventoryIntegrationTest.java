package com.esprit.awd.orderinventory;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.model.DeliveryStatus;
import com.esprit.awd.orderinventory.model.MovementType;
import com.esprit.awd.orderinventory.model.OrderStatus;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderInventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private String bearerToken;

    @BeforeEach
    void setUp() {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String jwt = Jwts.builder()
                .subject("seller@esprit.tn")
                .claim("roles", List.of("ROLE_SELLER"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(key)
                .compact();
        bearerToken = "Bearer " + jwt;
    }

    @Test
    void shouldRejectUnauthenticatedRequestWith401() throws Exception {
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void shouldCreateOrderDecrementStockAndRestoreOnCancel() throws Exception {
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
                .andExpect(jsonPath("$.lowStock").value(false));

        // Verifier la disponibilite avant commande
        mockMvc.perform(get("/api/v1/inventory/100/availability")
                        .param("quantity", "7")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.availableQuantity").value(10));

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
                .andExpect(jsonPath("$.delivery.trackingNumber", startsWith("TRK-")))
                .andReturn();

        JsonNode createdOrder = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long orderId = createdOrder.get("orderId").asLong();
        String trackingNumber = createdOrder.get("delivery").get("trackingNumber").asText();

        // Stock tombe a 3 => alerte stock bas
        mockMvc.perform(get("/api/v1/inventory/100")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityAvailable").value(3))
                .andExpect(jsonPath("$.lowStock").value(true));

        mockMvc.perform(get("/api/v1/inventory/low-stock")
                        .param("storeId", "10")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].productId", hasItem(100)));

        // Commander 5 unites alors qu'il reste 3 => 409 Conflict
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

        // Suivre la livraison par numero de suivi
        mockMvc.perform(get("/api/v1/deliveries/track/{trackingNumber}", trackingNumber)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Annuler la commande => stock retabli a 10
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", orderId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/inventory/100")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityAvailable").value(10))
                .andExpect(jsonPath("$.lowStock").value(false));

        // Historique des mouvements de stock (IN, OUT, RELEASE)
        mockMvc.perform(get("/api/v1/inventory/100/movements")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void shouldManageOrderItemsAndEnforceStateTransitions() throws Exception {
        // Initialiser 2 produits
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

        // Creer une commande avec 1 article (301 x 2 = 40.00)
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

        // Impossible de supprimer le dernier article restant (1..* UML) => 409
        mockMvc.perform(delete("/api/v1/orders/{orderId}/items/{itemId}", orderId, itemAId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isConflict());

        // Ajouter un second article (302 x 2 = 70.00 => total = 110.00)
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

        // Modifier la quantite de l'article 301 de 2 -> 5 (+3 reserves => stock 301 passe de 8 a 5, total = 170.00)
        UpdateOrderItemQuantityRequest qtyReq = new UpdateOrderItemQuantityRequest();
        qtyReq.setQuantity(5);

        mockMvc.perform(patch("/api/v1/orders/{orderId}/items/{itemId}", orderId, itemAId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(qtyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(170.00));

        mockMvc.perform(get("/api/v1/inventory/301")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityAvailable").value(5));

        // Supprimer l'article 302 => stock 302 retabli de 6 a 8, total = 100.00
        mockMvc.perform(delete("/api/v1/orders/{orderId}/items/{itemId}", orderId, itemBId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(100.00));

        mockMvc.perform(get("/api/v1/inventory/302")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityAvailable").value(8));

        // Enregistrer un mouvement de stock explicite (IN +5 sur 302 => 13)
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
    void shouldUpdateStockOrderAndDeliveryStatusesAndRejectInvalidTransitions() throws Exception {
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

        mockMvc.perform(put("/api/v1/stock/200")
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

        // Transition valide PENDING -> CONFIRMED
        UpdateOrderStatusRequest statusReq = new UpdateOrderStatusRequest();
        statusReq.setStatus(OrderStatus.CONFIRMED);

        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Transition invalide CONFIRMED -> PENDING => 409 Conflict
        UpdateOrderStatusRequest invalidStatusReq = new UpdateOrderStatusRequest();
        invalidStatusReq.setStatus(OrderStatus.PENDING);

        mockMvc.perform(patch("/api/v1/orders/{id}/status", orderId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidStatusReq)))
                .andExpect(status().isConflict());

        // Creer la livraison et rejeter un doublon (0..1 UML)
        DeliveryRequest deliveryReq = new DeliveryRequest();
        deliveryReq.setAddress("Rue de Marseille");
        deliveryReq.setCity("Sousse");

        MvcResult deliveryRes = mockMvc.perform(post("/api/v1/orders/{orderId}/delivery", orderId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deliveryReq)))
                .andExpect(status().isCreated())
                .andReturn();

        mockMvc.perform(post("/api/v1/orders/{orderId}/delivery", orderId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deliveryReq)))
                .andExpect(status().isConflict());

        long deliveryId = objectMapper.readTree(deliveryRes.getResponse().getContentAsString()).get("id").asLong();

        UpdateDeliveryStatusRequest delStatusReq = new UpdateDeliveryStatusRequest();
        delStatusReq.setStatus(DeliveryStatus.DELIVERED);

        mockMvc.perform(patch("/api/v1/deliveries/{id}/status", deliveryId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(delStatusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.deliveryDate").isNotEmpty());

        mockMvc.perform(get("/api/v1/orders/{id}", orderId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        // Transition invalide DELIVERED -> PENDING sur la livraison => 409 Conflict
        UpdateDeliveryStatusRequest invalidDelReq = new UpdateDeliveryStatusRequest();
        invalidDelReq.setStatus(DeliveryStatus.PENDING);
        mockMvc.perform(patch("/api/v1/deliveries/{id}/status", deliveryId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDelReq)))
                .andExpect(status().isConflict());
    }
}
