package com.esprit.awd.orderinventory;

import com.esprit.awd.orderinventory.dto.InventoryResponse;
import com.esprit.awd.orderinventory.event.DomainEvent;
import com.esprit.awd.orderinventory.event.ProductCreatedPayload;
import com.esprit.awd.orderinventory.event.ProductEventConsumer;
import com.esprit.awd.orderinventory.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ProductEventConsumerTest {

    @Autowired
    private ProductEventConsumer productEventConsumer;

    @Autowired
    private InventoryService inventoryService;

    @Test
    void shouldInitializeInventoryWhenProductCreatedEventIsReceived() {
        ProductCreatedPayload payload = new ProductCreatedPayload();
        payload.setProductId(999L);
        payload.setStoreId(55L);
        payload.setPrice(new BigDecimal("149.50"));
        payload.setSku("SKU-EVT-999");
        payload.setInitialQuantity(12);

        productEventConsumer.handleProductCreated(new DomainEvent<>("ProductCreated", payload));

        InventoryResponse saved = inventoryService.getByProductId(999L);
        assertThat(saved.getProductId()).isEqualTo(999L);
        assertThat(saved.getStoreId()).isEqualTo(55L);
        assertThat(saved.getQuantityAvailable()).isEqualTo(12);
        assertThat(saved.getUnitPrice()).isEqualByComparingTo("149.50");
        assertThat(saved.getSku()).isEqualTo("SKU-EVT-999");
    }
}
