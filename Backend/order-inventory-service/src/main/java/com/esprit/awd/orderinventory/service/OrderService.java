package com.esprit.awd.orderinventory.service;

import com.esprit.awd.orderinventory.client.StoreProductDto;
import com.esprit.awd.orderinventory.client.StoreServiceClient;
import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.event.OrderEventPublisher;
import com.esprit.awd.orderinventory.exception.InvalidStateTransitionException;
import com.esprit.awd.orderinventory.exception.ResourceNotFoundException;
import com.esprit.awd.orderinventory.model.*;
import com.esprit.awd.orderinventory.repository.OrderRepository;
import com.esprit.awd.orderinventory.security.StoreAuthorizationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private static final DateTimeFormatter DATE_PREFIX = DateTimeFormatter.BASIC_ISO_DATE;

    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;
    private final DeliveryService deliveryService;
    private final OrderEventPublisher eventPublisher;
    private final OrderInventoryMapper mapper;
    private final StoreAuthorizationService authorizationService;
    private final StoreServiceClient storeServiceClient;

    @Value("${app.clients.store.validation-enabled:false}")
    private boolean storeValidationEnabled;

    public OrderService(OrderRepository orderRepository,
                        InventoryService inventoryService,
                        DeliveryService deliveryService,
                        OrderEventPublisher eventPublisher,
                        OrderInventoryMapper mapper,
                        StoreAuthorizationService authorizationService,
                        StoreServiceClient storeServiceClient) {
        this.orderRepository = orderRepository;
        this.inventoryService = inventoryService;
        this.deliveryService = deliveryService;
        this.eventPublisher = eventPublisher;
        this.mapper = mapper;
        this.authorizationService = authorizationService;
        this.storeServiceClient = storeServiceClient;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        authorizationService.verifyStoreAccess(request.getStoreId());

        Order order = Order.createOrder(generateOrderNumber(), request.getStoreId(), request.getCustomerId(), request.getNotes());
        populateCustomerInfo(order, request);

        for (OrderItemRequest itemReq : request.getItems()) {
            StoreProductDto storeProduct = fetchStoreProductIfEnabled(itemReq.getProductId(), request.getStoreId());
            Inventory inventory = inventoryService.reserveForOrder(
                    itemReq.getProductId(),
                    itemReq.getQuantity(),
                    order.getOrderNumber()
            );

            String resolvedName = (itemReq.getProductName() != null && !itemReq.getProductName().isBlank())
                    ? itemReq.getProductName()
                    : (storeProduct != null ? storeProduct.getName() : null);

            BigDecimal resolvedPrice = resolveUnitPrice(itemReq, inventory, storeProduct);
            OrderItem existingItem = findItemByProductId(order, itemReq.getProductId());
            if (existingItem != null) {
                existingItem.updateQuantity(existingItem.getQuantity() + itemReq.getQuantity());
            } else {
                order.addItem(new OrderItem(inventory, resolvedName, itemReq.getQuantity(), resolvedPrice));
            }
        }

        if (request.getDelivery() != null) {
            order.attachDelivery(deliveryService.buildDeliveryEntity(request.getDelivery()));
        }

        order.calculateTotal();
        Order saved = orderRepository.save(order);
        eventPublisher.publishOrderCreated(saved);
        return mapper.toOrderResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> getOrders(Long storeId,
                                                  OrderStatus status,
                                                  Long customerId,
                                                  int page,
                                                  int size) {
        if (storeId != null) {
            authorizationService.verifyStoreAccess(storeId);
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("orderDate").descending());
        Page<Order> result = orderRepository.searchOrders(storeId, status, customerId, pageable);
        return PagedResponse.from(result.map(mapper::toOrderResponse));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = findOrderOrThrow(id);
        authorizationService.verifyOrderAccess(order);
        return mapper.toOrderResponse(order);
    }

    @Transactional
    public OrderResponse updateOrder(Long id, UpdateOrderRequest request) {
        Order order = findModifiableOrderOrThrow(id);
        authorizationService.verifyOrderAccess(order);

        if (request.getCustomerName() != null) {
            order.setCustomerName(request.getCustomerName());
        }
        if (request.getCustomerEmail() != null) {
            order.setCustomerEmail(request.getCustomerEmail());
        }
        if (request.getCustomerPhone() != null) {
            order.setCustomerPhone(request.getCustomerPhone());
        }
        if (request.getNotes() != null) {
            order.setNotes(request.getNotes());
        }
        order.updateStatus(order.getStatus());
        Order saved = orderRepository.save(order);
        return mapper.toOrderResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderItemResponse> getOrderItems(Long orderId) {
        Order order = findOrderOrThrow(orderId);
        authorizationService.verifyOrderAccess(order);
        return order.getItems().stream()
                .map(mapper::toOrderItemResponse)
                .toList();
    }

    @Transactional
    public OrderResponse addOrderItem(Long orderId, OrderItemRequest request) {
        Order order = findModifiableOrderOrThrow(orderId);
        authorizationService.verifyOrderAccess(order);

        StoreProductDto storeProduct = fetchStoreProductIfEnabled(request.getProductId(), order.getStoreId());
        Inventory inventory = inventoryService.reserveForOrder(
                request.getProductId(),
                request.getQuantity(),
                order.getOrderNumber()
        );

        OrderItem existingItem = findItemByProductId(order, request.getProductId());
        if (existingItem != null) {
            existingItem.updateQuantity(existingItem.getQuantity() + request.getQuantity());
        } else {
            String resolvedName = (request.getProductName() != null && !request.getProductName().isBlank())
                    ? request.getProductName()
                    : (storeProduct != null ? storeProduct.getName() : null);
            BigDecimal resolvedPrice = resolveUnitPrice(request, inventory, storeProduct);
            order.addItem(new OrderItem(inventory, resolvedName, request.getQuantity(), resolvedPrice));
        }

        order.calculateTotal();
        order.updateStatus(order.getStatus());
        Order saved = orderRepository.save(order);
        return mapper.toOrderResponse(saved);
    }

    @Transactional
    public OrderResponse updateOrderItemQuantity(Long orderId, Long itemId, Integer newQuantity) {
        Order order = findModifiableOrderOrThrow(orderId);
        authorizationService.verifyOrderAccess(order);
        OrderItem item = findOrderItemOrThrow(order, itemId);

        int currentQuantity = item.getQuantity();
        int delta = newQuantity - currentQuantity;
        if (delta > 0) {
            inventoryService.reserveForOrder(item.getProductId(), delta, order.getOrderNumber());
        } else if (delta < 0) {
            inventoryService.releaseForOrderUpdate(
                    item.getProductId(),
                    Math.abs(delta),
                    "Reduction quantite commande " + order.getOrderNumber(),
                    order.getOrderNumber()
            );
        }

        item.updateQuantity(newQuantity);
        order.calculateTotal();
        order.updateStatus(order.getStatus());
        Order saved = orderRepository.save(order);
        return mapper.toOrderResponse(saved);
    }

    @Transactional
    public OrderResponse removeOrderItem(Long orderId, Long itemId) {
        Order order = findModifiableOrderOrThrow(orderId);
        authorizationService.verifyOrderAccess(order);
        OrderItem item = findOrderItemOrThrow(order, itemId);

        if (order.getItems().size() <= 1) {
            throw new InvalidStateTransitionException(
                    "Une commande doit contenir au moins un article ; utilisez l'annulation pour supprimer la commande"
            );
        }

        inventoryService.releaseForOrderUpdate(
                item.getProductId(),
                item.getQuantity(),
                "Suppression article commande " + order.getOrderNumber(),
                order.getOrderNumber()
        );

        order.removeItem(item);
        order.calculateTotal();
        order.updateStatus(order.getStatus());
        Order saved = orderRepository.save(order);
        return mapper.toOrderResponse(saved);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, OrderStatus newStatus) {
        Order order = findOrderOrThrow(id);
        authorizationService.verifyOrderAccess(order);
        OrderStatus previousStatus = order.getStatus();

        if (previousStatus == newStatus) {
            return mapper.toOrderResponse(order);
        }
        if (!previousStatus.canTransitionTo(newStatus)) {
            throw new InvalidStateTransitionException(
                    "Transition de commande interdite de " + previousStatus + " vers " + newStatus
            );
        }

        if (newStatus == OrderStatus.CANCELLED) {
            return cancelOrderInternal(order, previousStatus);
        }

        if ((newStatus == OrderStatus.SHIPPED || newStatus == OrderStatus.DELIVERED)
                && (previousStatus == OrderStatus.PENDING
                || previousStatus == OrderStatus.CONFIRMED
                || previousStatus == OrderStatus.PROCESSING)) {
            for (OrderItem item : order.getItems()) {
                inventoryService.commitReservedForOrder(item.getProductId(), item.getQuantity(), order.getOrderNumber());
            }
        }

        order.updateStatus(newStatus);
        Order saved = orderRepository.save(order);
        eventPublisher.publishOrderStatusUpdated(saved, previousStatus);
        return mapper.toOrderResponse(saved);
    }

    @Transactional
    public OrderResponse cancelOrder(Long id) {
        Order order = findOrderOrThrow(id);
        authorizationService.verifyOrderAccess(order);
        OrderStatus previousStatus = order.getStatus();

        if (previousStatus == OrderStatus.CANCELLED) {
            throw new InvalidStateTransitionException("La commande est deja annulee");
        }
        if (previousStatus == OrderStatus.DELIVERED) {
            throw new InvalidStateTransitionException("Impossible d'annuler une commande deja livree");
        }

        return cancelOrderInternal(order, previousStatus);
    }

    private OrderResponse cancelOrderInternal(Order order, OrderStatus previousStatus) {
        boolean wasShipped = previousStatus == OrderStatus.SHIPPED;
        for (OrderItem item : order.getItems()) {
            inventoryService.releaseForCancelledOrder(
                    item.getProductId(),
                    item.getQuantity(),
                    order.getOrderNumber(),
                    wasShipped
            );
        }
        order.cancelOrder();
        Order saved = orderRepository.save(order);
        eventPublisher.publishOrderStatusUpdated(saved, previousStatus);
        return mapper.toOrderResponse(saved);
    }

    private StoreProductDto fetchStoreProductIfEnabled(Long productId, Long storeId) {
        if (!storeValidationEnabled) {
            return null;
        }
        StoreProductDto dto = storeServiceClient.getProductById(productId);
        if (dto == null) {
            throw new IllegalStateException(
                    "store-service indisponible pour verifier le produit " + productId
            );
        }
        if (dto.getStoreId() != null && storeId != null && !dto.getStoreId().equals(storeId)) {
            throw new IllegalArgumentException(
                    "Le produit " + productId + " n'appartient pas a la boutique " + storeId
            );
        }
        return dto;
    }

    private BigDecimal resolveUnitPrice(OrderItemRequest itemReq, Inventory inventory, StoreProductDto storeProduct) {
        BigDecimal resolvedPrice = itemReq.getUnitPrice() != null
                ? itemReq.getUnitPrice()
                : (inventory.getUnitPrice() != null ? inventory.getUnitPrice()
                : (storeProduct != null ? storeProduct.getPrice() : null));

        if (resolvedPrice == null || resolvedPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Le prix unitaire est obligatoire pour le produit " + itemReq.getProductId()
            );
        }
        return resolvedPrice;
    }

    private void populateCustomerInfo(Order order, CreateOrderRequest request) {
        Long customerId = request.getCustomerId();
        if (request.getCustomer() != null) {
            if (customerId == null) {
                customerId = request.getCustomer().getId();
            }
            order.setCustomerName(request.getCustomer().getName());
            order.setCustomerEmail(request.getCustomer().getEmail());
            order.setCustomerPhone(request.getCustomer().getPhone());
        }
        order.setCustomerId(customerId);
    }

    private Order findOrderOrThrow(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Commande introuvable : " + id));
    }

    private Order findModifiableOrderOrThrow(Long orderId) {
        Order order = findOrderOrThrow(orderId);
        if (!order.getStatus().isModifiable()) {
            throw new InvalidStateTransitionException(
                    "Impossible de modifier les articles d'une commande au statut " + order.getStatus()
            );
        }
        return order;
    }

    private OrderItem findOrderItemOrThrow(Order order, Long itemId) {
        return order.getItems().stream()
                .filter(i -> itemId.equals(i.getId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Article " + itemId + " introuvable dans la commande " + order.getId()
                ));
    }

    private OrderItem findItemByProductId(Order order, Long productId) {
        return order.getItems().stream()
                .filter(i -> productId.equals(i.getProductId()))
                .findFirst()
                .orElse(null);
    }

    private String generateOrderNumber() {
        String datePart = LocalDate.now().format(DATE_PREFIX);
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "ORD-" + datePart + "-" + randomPart;
    }
}
