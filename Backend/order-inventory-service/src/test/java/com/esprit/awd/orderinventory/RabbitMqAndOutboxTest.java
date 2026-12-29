package com.esprit.awd.orderinventory;

import com.esprit.awd.orderinventory.event.*;
import com.esprit.awd.orderinventory.model.Inventory;
import com.esprit.awd.orderinventory.model.Order;
import com.esprit.awd.orderinventory.model.OutboxEvent;
import com.esprit.awd.orderinventory.model.OutboxEventStatus;
import com.esprit.awd.orderinventory.repository.OutboxEventRepository;
import com.esprit.awd.orderinventory.repository.ProcessedEventRepository;
import com.esprit.awd.orderinventory.service.InventoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest
class RabbitMqAndOutboxTest {

    @Autowired
    private ProductEventConsumer productEventConsumer;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void cleanOutbox() {
        outboxEventRepository.deleteAll();
    }

    @Test
    void shouldInitializeInventoryIdempotentlyOnDuplicateProductCreatedEvents() {
        ProductCreatedPayload payload = new ProductCreatedPayload();
        payload.setProductId(999L);
        payload.setStoreId(55L);
        payload.setPrice(new BigDecimal("149.50"));
        payload.setSku("SKU-EVT-999");
        payload.setInitialQuantity(12);

        DomainEvent<ProductCreatedPayload> event = new DomainEvent<>("ProductCreated", "corr-123", payload);
        productEventConsumer.handleProductCreated(event);

        // Envoi en doublon du meme eventId avec une quantite differente => doit etre ignore
        payload.setInitialQuantity(999);
        productEventConsumer.handleProductCreated(event);

        var saved = inventoryService.getByProductId(999L);
        assertThat(saved.getQuantityAvailable()).isEqualTo(12);
        assertThat(saved.getUnitPrice()).isEqualByComparingTo("149.50");
        assertThat(processedEventRepository.existsById(event.getEventId())).isTrue();
    }

    @Test
    void shouldPersistOutboxEventsAndDispatchWithCorrelationId() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        ApplicationEventPublisher springPublisher = mock(ApplicationEventPublisher.class);
        OrderEventPublisher publisher = new OrderEventPublisher(
                rabbitTemplate, outboxEventRepository, springPublisher, objectMapper
        );
        ReflectionTestUtils.setField(publisher, "rabbitEnabled", true);
        ReflectionTestUtils.setField(publisher, "exchange", "tijara360.events");
        ReflectionTestUtils.setField(publisher, "orderCreatedKey", "order.created");
        ReflectionTestUtils.setField(publisher, "stockLowKey", "inventory.stock.low");

        Order order = Order.createOrder("ORD-OUTBOX-1", 1L, 10L, null);
        order.setTotalAmount(new BigDecimal("199.00"));
        Inventory lowInv = new Inventory(888L, 1L, 2, 5, new BigDecimal("99.50"));

        publisher.publishOrderCreated(order);
        publisher.publishStockLow(lowInv);
        publisher.flushPendingOutbox();

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq("tijara360.events"), eq("order.created"), any(DomainEvent.class), any(MessagePostProcessor.class));
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq("tijara360.events"), eq("inventory.stock.low"), any(DomainEvent.class), any(MessagePostProcessor.class));

        List<OutboxEvent> all = outboxEventRepository.findAll();
        assertThat(all).anyMatch(e -> "OrderCreated".equals(e.getEventType()) && e.getStatus() == OutboxEventStatus.SENT);
        assertThat(all).anyMatch(e -> "StockLow".equals(e.getEventType()) && e.getStatus() == OutboxEventStatus.SENT);
    }

    @Test
    void shouldMarkOutboxFailedAndIncrementRetryWhenBrokerFails() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        doThrow(new RuntimeException("Broker unreachable")).when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
        ApplicationEventPublisher springPublisher = mock(ApplicationEventPublisher.class);
        OrderEventPublisher publisher = new OrderEventPublisher(
                rabbitTemplate, outboxEventRepository, springPublisher, objectMapper
        );
        ReflectionTestUtils.setField(publisher, "rabbitEnabled", true);
        ReflectionTestUtils.setField(publisher, "exchange", "tijara360.events");
        ReflectionTestUtils.setField(publisher, "stockLowKey", "inventory.stock.low");

        Inventory lowInv = new Inventory(777L, 1L, 1, 5, new BigDecimal("10.00"));
        publisher.publishStockLow(lowInv);
        publisher.flushPendingOutbox();

        List<OutboxEvent> failed = outboxEventRepository.findAll().stream()
                .filter(e -> "StockLow".equals(e.getEventType()) && e.getStatus() == OutboxEventStatus.FAILED)
                .toList();
        assertThat(failed).isNotEmpty();
        assertThat(failed.get(0).getRetryCount()).isGreaterThanOrEqualTo(1);
        assertThat(failed.get(0).getLastError()).contains("Broker unreachable");
    }
}
