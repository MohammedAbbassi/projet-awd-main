package com.esprit.awd.orderinventory.service;

import com.esprit.awd.orderinventory.dto.DeliveryRequest;
import com.esprit.awd.orderinventory.dto.DeliveryResponse;
import com.esprit.awd.orderinventory.dto.PagedResponse;
import com.esprit.awd.orderinventory.dto.UpdateDeliveryStatusRequest;
import com.esprit.awd.orderinventory.event.OrderEventPublisher;
import com.esprit.awd.orderinventory.exception.DuplicateResourceException;
import com.esprit.awd.orderinventory.exception.InvalidStateTransitionException;
import com.esprit.awd.orderinventory.exception.ResourceNotFoundException;
import com.esprit.awd.orderinventory.model.Delivery;
import com.esprit.awd.orderinventory.model.DeliveryStatus;
import com.esprit.awd.orderinventory.model.Order;
import com.esprit.awd.orderinventory.model.OrderItem;
import com.esprit.awd.orderinventory.model.OrderStatus;
import com.esprit.awd.orderinventory.repository.DeliveryRepository;
import com.esprit.awd.orderinventory.repository.OrderRepository;
import com.esprit.awd.orderinventory.security.StoreAuthorizationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;
    private final OrderEventPublisher eventPublisher;
    private final OrderInventoryMapper mapper;
    private final StoreAuthorizationService authorizationService;

    public DeliveryService(DeliveryRepository deliveryRepository,
                           OrderRepository orderRepository,
                           InventoryService inventoryService,
                           OrderEventPublisher eventPublisher,
                           OrderInventoryMapper mapper,
                           StoreAuthorizationService authorizationService) {
        this.deliveryRepository = deliveryRepository;
        this.orderRepository = orderRepository;
        this.inventoryService = inventoryService;
        this.eventPublisher = eventPublisher;
        this.mapper = mapper;
        this.authorizationService = authorizationService;
    }

    @Transactional
    public DeliveryResponse createDelivery(Long orderId, DeliveryRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande introuvable : " + orderId));
        authorizationService.verifyOrderAccess(order);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidStateTransitionException("Impossible de creer une livraison pour une commande annulee");
        }
        if (order.getDelivery() != null) {
            throw new DuplicateResourceException("Une livraison existe deja pour la commande " + orderId);
        }

        Delivery delivery = buildDeliveryEntity(request);
        order.attachDelivery(delivery);
        Delivery saved = deliveryRepository.save(delivery);
        return mapper.toDeliveryResponse(saved);
    }

    public Delivery buildDeliveryEntity(DeliveryRequest request) {
        String trackingNumber = "TRK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return Delivery.createDelivery(
                request.getAddress(),
                request.getCity(),
                request.getCountry(),
                request.getCarrier(),
                trackingNumber,
                request.getEstimatedDeliveryDate()
        );
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getById(Long deliveryId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Livraison introuvable : " + deliveryId));
        authorizationService.verifyOrderAccess(delivery.getOrder());
        return mapper.toDeliveryResponse(delivery);
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getByOrderId(Long orderId) {
        Delivery delivery = deliveryRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Livraison introuvable pour la commande " + orderId));
        authorizationService.verifyOrderAccess(delivery.getOrder());
        return mapper.toDeliveryResponse(delivery);
    }

    @Transactional(readOnly = true)
    public DeliveryResponse trackByNumber(String trackingNumber) {
        Delivery delivery = deliveryRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun suivi trouve pour le numero " + trackingNumber));
        authorizationService.verifyOrderAccess(delivery.getOrder());
        return mapper.toDeliveryResponse(delivery);
    }

    @Transactional(readOnly = true)
    public PagedResponse<DeliveryResponse> listDeliveries(DeliveryStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Delivery> result = (status != null)
                ? deliveryRepository.findByStatus(status, pageable)
                : deliveryRepository.findAll(pageable);
        return PagedResponse.from(result.map(mapper::toDeliveryResponse));
    }

    @Transactional
    public DeliveryResponse updateDeliveryStatus(Long deliveryId, UpdateDeliveryStatusRequest request) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Livraison introuvable : " + deliveryId));

        Order order = delivery.getOrder();
        authorizationService.verifyOrderAccess(order);

        DeliveryStatus currentStatus = delivery.getStatus();
        DeliveryStatus targetStatus = request.getStatus();

        if (currentStatus != targetStatus && !currentStatus.canTransitionTo(targetStatus)) {
            throw new InvalidStateTransitionException(
                    "Transition de livraison interdite de " + currentStatus + " vers " + targetStatus
            );
        }

        if (order != null && order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidStateTransitionException("Impossible de modifier la livraison d'une commande annulee");
        }

        delivery.updateDeliveryStatus(targetStatus);
        if (request.getCarrier() != null) {
            delivery.setCarrier(request.getCarrier());
        }
        if (request.getDeliveryDate() != null) {
            delivery.setDeliveryDate(request.getDeliveryDate());
        }

        if (order != null) {
            OrderStatus previousOrderStatus = order.getStatus();
            if (targetStatus == DeliveryStatus.IN_TRANSIT
                    && previousOrderStatus != OrderStatus.SHIPPED
                    && previousOrderStatus != OrderStatus.DELIVERED) {
                commitReservedStockIfNeeded(order);
                order.updateStatus(OrderStatus.SHIPPED);
                eventPublisher.publishOrderStatusUpdated(order, previousOrderStatus);
            } else if (targetStatus == DeliveryStatus.DELIVERED && previousOrderStatus != OrderStatus.DELIVERED) {
                commitReservedStockIfNeeded(order);
                order.updateStatus(OrderStatus.DELIVERED);
                eventPublisher.publishOrderStatusUpdated(order, previousOrderStatus);
            }
        }

        Delivery saved = deliveryRepository.save(delivery);
        return mapper.toDeliveryResponse(saved);
    }

    private void commitReservedStockIfNeeded(Order order) {
        if (order.getStatus() == OrderStatus.PENDING
                || order.getStatus() == OrderStatus.CONFIRMED
                || order.getStatus() == OrderStatus.PROCESSING) {
            for (OrderItem item : order.getItems()) {
                inventoryService.commitReservedForOrder(item.getProductId(), item.getQuantity(), order.getOrderNumber());
            }
        }
    }
}
