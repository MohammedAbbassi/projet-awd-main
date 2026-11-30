package com.esprit.awd.orderinventory.event;

import com.esprit.awd.orderinventory.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ProductEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ProductEventConsumer.class);

    private final InventoryService inventoryService;

    public ProductEventConsumer(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @RabbitListener(queues = "${app.rabbitmq.queues.product-created:order-inventory.product-created.queue}")
    public void handleProductCreated(DomainEvent<ProductCreatedPayload> event) {
        if (event == null || event.getPayload() == null || event.getPayload().getProductId() == null) {
            log.warn("Evenement ProductCreated ignore : payload incomplet");
            return;
        }
        ProductCreatedPayload payload = event.getPayload();
        log.info("Reception de l'evenement ProductCreated pour productId={} (storeId={})",
                payload.getProductId(), payload.getStoreId());
        inventoryService.initializeFromProductEvent(payload);
    }
}
