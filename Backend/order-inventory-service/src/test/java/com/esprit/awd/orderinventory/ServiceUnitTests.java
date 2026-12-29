package com.esprit.awd.orderinventory;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.event.OrderEventPublisher;
import com.esprit.awd.orderinventory.exception.DuplicateResourceException;
import com.esprit.awd.orderinventory.exception.InsufficientStockException;
import com.esprit.awd.orderinventory.exception.InvalidStateTransitionException;
import com.esprit.awd.orderinventory.model.*;
import com.esprit.awd.orderinventory.repository.DeliveryRepository;
import com.esprit.awd.orderinventory.repository.InventoryRepository;
import com.esprit.awd.orderinventory.repository.OrderRepository;
import com.esprit.awd.orderinventory.repository.StockMovementRepository;
import com.esprit.awd.orderinventory.security.StoreAuthorizationService;
import com.esprit.awd.orderinventory.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceUnitTests {

    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private StockMovementRepository stockMovementRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DeliveryRepository deliveryRepository;
    @Mock
    private OrderEventPublisher eventPublisher;
    @Mock
    private StoreAuthorizationService authorizationService;

    @Spy
    private OrderInventoryMapper mapper = new OrderInventoryMapper();

    @Test
    void inventoryServiceReserveTriggersLowStockAndPreventsDuplicateMovement() {
        InventoryService service = new InventoryService(
                inventoryRepository, stockMovementRepository, eventPublisher, mapper, authorizationService
        );
        Inventory inv = new Inventory(10L, 1L, 7, 5, new BigDecimal("50.00"));
        when(inventoryRepository.findByProductId(10L)).thenReturn(Optional.of(inv));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(a -> a.getArgument(0));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(a -> a.getArgument(0));

        Inventory reserved = service.reserveForOrder(10L, 3, "ORD-1");
        assertThat(reserved.getQuantityAvailable()).isEqualTo(4);
        assertThat(reserved.getQuantityReserved()).isEqualTo(3);
        verify(eventPublisher).publishStockLow(reserved);

        RecordStockMovementRequest dupReq = new RecordStockMovementRequest();
        dupReq.setMovementType(MovementType.IN);
        dupReq.setQuantity(5);
        dupReq.setReferenceId("REF-DUP");
        when(stockMovementRepository.existsByInventoryIdAndMovementTypeAndReferenceId(
                inv.getId(), MovementType.IN, "REF-DUP")).thenReturn(true);

        assertThatThrownBy(() -> service.recordMovement(10L, dupReq))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void inventoryServiceThrowsOnInsufficientStock() {
        InventoryService service = new InventoryService(
                inventoryRepository, stockMovementRepository, eventPublisher, mapper, authorizationService
        );
        Inventory inv = new Inventory(10L, 1L, 2, 5, new BigDecimal("50.00"));
        when(inventoryRepository.findByProductId(10L)).thenReturn(Optional.of(inv));

        assertThatThrownBy(() -> service.reserveForOrder(10L, 5, "ORD-FAIL"))
                .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void deliveryServiceRejectsDuplicateDeliveryAndSyncsOrderOnDelivered() {
        InventoryService invService = mock(InventoryService.class);
        DeliveryService deliveryService = new DeliveryService(
                deliveryRepository, orderRepository, invService, eventPublisher, mapper, authorizationService
        );

        Order order = Order.createOrder("ORD-1", 1L, 5L, null);
        Inventory inv = new Inventory(10L, 1L, 5, 2, new BigDecimal("30.00"));
        order.addItem(new OrderItem(inv, "Item", 2, new BigDecimal("30.00")));
        order.attachDelivery(Delivery.createDelivery("Rue 1", "Tunis", "TN", "DHL", "TRK-AAA111"));

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        DeliveryRequest req = new DeliveryRequest();
        req.setAddress("Rue 2");
        assertThatThrownBy(() -> deliveryService.createDelivery(1L, req))
                .isInstanceOf(DuplicateResourceException.class);

        Delivery existing = order.getDelivery();
        when(deliveryRepository.findById(9L)).thenReturn(Optional.of(existing));
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(a -> a.getArgument(0));

        UpdateDeliveryStatusRequest statusReq = new UpdateDeliveryStatusRequest();
        statusReq.setStatus(DeliveryStatus.DELIVERED);
        DeliveryResponse response = deliveryService.updateDeliveryStatus(9L, statusReq);

        assertThat(response.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        verify(invService).commitReservedForOrder(10L, 2, "ORD-1");
        verify(eventPublisher).publishOrderStatusUpdated(order, OrderStatus.PENDING);
    }

    @Test
    void orderServiceCalculatesTotalAndRejectsCancellationAfterDelivered() {
        InventoryService invService = mock(InventoryService.class);
        DeliveryService delService = mock(DeliveryService.class);
        OrderService orderService = new OrderService(
                orderRepository, invService, delService, eventPublisher, mapper, authorizationService, null
        );

        Inventory inv = new Inventory(1L, 1L, 20, 5, new BigDecimal("25.00"));
        when(invService.reserveForOrder(eq(1L), eq(3), anyString())).thenReturn(inv);
        when(orderRepository.save(any(Order.class))).thenAnswer(a -> a.getArgument(0));

        OrderItemRequest itemReq = new OrderItemRequest();
        itemReq.setProductId(1L);
        itemReq.setQuantity(3);
        CreateOrderRequest createReq = new CreateOrderRequest();
        createReq.setStoreId(1L);
        createReq.setCustomerId(2L);
        createReq.setItems(List.of(itemReq));

        OrderResponse created = orderService.createOrder(createReq);
        assertThat(created.getTotal()).isEqualByComparingTo("75.00");
        verify(eventPublisher).publishOrderCreated(any(Order.class));

        Order delivered = Order.createOrder("ORD-DEL", 1L, 2L, null);
        delivered.updateStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(77L)).thenReturn(Optional.of(delivered));

        assertThatThrownBy(() -> orderService.cancelOrder(77L))
                .isInstanceOf(InvalidStateTransitionException.class);
    }
}
