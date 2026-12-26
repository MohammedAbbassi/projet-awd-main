package com.esprit.awd.orderinventory.event;

import com.esprit.awd.orderinventory.model.ProcessedEvent;
import com.esprit.awd.orderinventory.repository.ProcessedEventRepository;
import com.esprit.awd.orderinventory.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProductEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ProductEventConsumer.class);

    private final InventoryService inventoryService;
    private final ProcessedEventRepository processedEventRepository;

    public ProductEventConsumer(InventoryService inventoryService,
                                ProcessedEventRepository processedEventRepository) {
        this.inventoryService = inventoryService;
        this.processedEventRepository = processedEventRepository;
    }

    @RabbitListener(queues = "${app.rabbitmq.queues.product-created:order-inventory.product-created.queue}")
    @Transactional
    public void handleProductCreated(DomainEvent<ProductCreatedPayload> event) {
        if (event == null || event.getPayload() == null || event.getPayload().getProductId() == null) {
            log.warn("Evenement ProductCreated ignore : payload incomplet");
            return;
        }

        String previousCorrelation = MDC.get("correlationId");
        if (event.getCorrelationId() != null && !event.getCorrelationId().isBlank()) {
            MDC.put("correlationId", event.getCorrelationId());
        }

        try {
            if (event.getEventId() != null && processedEventRepository.existsById(event.getEventId())) {
                log.info("Evenement ProductCreated deja traite (idempotence), ignore : eventId={}", event.getEventId());
                return;
            }

            ProductCreatedPayload payload = event.getPayload();
            log.info("Reception de l'evenement ProductCreated pour productId={} (storeId={}, eventId={})",
                    payload.getProductId(), payload.getStoreId(), event.getEventId());
            inventoryService.initializeFromProductEvent(payload);

            if (event.getEventId() != null && !event.getEventId().isBlank()) {
                processedEventRepository.save(new ProcessedEvent(event.getEventId(), "ProductCreated"));
            }
        } finally {
            if (previousCorrelation != null) {
                MDC.put("correlationId", previousCorrelation);
            } else {
                MDC.remove("correlationId");
            }
        }
    }
}
