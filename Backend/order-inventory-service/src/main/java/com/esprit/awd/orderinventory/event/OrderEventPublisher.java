package com.esprit.awd.orderinventory.event;

import com.esprit.awd.orderinventory.model.Inventory;
import com.esprit.awd.orderinventory.model.Order;
import com.esprit.awd.orderinventory.model.OrderStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.enabled:true}")
    private boolean rabbitEnabled;

    @Value("${app.rabbitmq.exchange:tijara360.events}")
    private String exchange;

    @Value("${app.rabbitmq.routing-keys.order-created:order.created}")
    private String orderCreatedKey;

    @Value("${app.rabbitmq.routing-keys.order-cancelled:order.cancelled}")
    private String orderCancelledKey;

    @Value("${app.rabbitmq.routing-keys.order-status-updated:order.status.updated}")
    private String orderStatusUpdatedKey;

    @Value("${app.rabbitmq.routing-keys.stock-low:inventory.stock.low}")
    private String stockLowKey;

    public OrderEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishOrderCreated(Order order) {
        OrderCreatedPayload payload = new OrderCreatedPayload(order.getId(), order.getStoreId(), order.getTotalAmount());
        publish(orderCreatedKey, new DomainEvent<>("OrderCreated", payload));
    }

    public void publishOrderStatusUpdated(Order order, OrderStatus previousStatus) {
        OrderStatusChangedPayload payload = new OrderStatusChangedPayload(
                order.getId(),
                order.getStoreId(),
                previousStatus.name(),
                order.getStatus().name()
        );
        String type = order.getStatus() == OrderStatus.CANCELLED ? "OrderCancelled" : "OrderStatusUpdated";
        String routingKey = order.getStatus() == OrderStatus.CANCELLED ? orderCancelledKey : orderStatusUpdatedKey;
        publish(routingKey, new DomainEvent<>(type, payload));
    }

    public void publishStockLow(Inventory inventory) {
        StockLowPayload payload = new StockLowPayload(
                inventory.getProductId(),
                inventory.getQuantityAvailable(),
                inventory.getMinimumQuantity()
        );
        publish(stockLowKey, new DomainEvent<>("StockLow", payload));
    }

    private void publish(String routingKey, DomainEvent<?> event) {
        if (!rabbitEnabled) {
            log.debug("Publication RabbitMQ desactivee pour l'evenement {} ({})", event.getType(), event.getEventId());
            return;
        }
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info("Evenement publie [{}] sur {}/{} (id={})", event.getType(), exchange, routingKey, event.getEventId());
        } catch (Exception ex) {
            // Ne pas bloquer la transaction HTTP si le broker RabbitMQ n'est pas demarre en local
            log.warn("Impossible de publier l'evenement {} sur RabbitMQ : {}", event.getType(), ex.getMessage());
        }
    }
}
