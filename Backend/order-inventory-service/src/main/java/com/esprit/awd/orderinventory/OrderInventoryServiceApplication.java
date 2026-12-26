package com.esprit.awd.orderinventory;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.repository.InventoryRepository;
import com.esprit.awd.orderinventory.repository.OrderRepository;
import com.esprit.awd.orderinventory.service.InventoryService;
import com.esprit.awd.orderinventory.service.OrderService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.math.BigDecimal;
import java.util.List;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableDiscoveryClient
@EnableFeignClients
@EnableScheduling
public class OrderInventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderInventoryServiceApplication.class, args);
    }

    /**
     * Jeu de donnees initial (stocks + commande de demonstration) pour faciliter les tests Swagger/Postman.
     */
    @Bean
    public CommandLineRunner seedInitialData(InventoryRepository inventoryRepository,
                                             OrderRepository orderRepository,
                                             InventoryService inventoryService,
                                             OrderService orderService) {
        return args -> {
            if (inventoryRepository.count() == 0) {
                seedItem(inventoryService, 1L, 1L, "SKU-MODE-001", 25, 5, new BigDecimal("89.00"));
                seedItem(inventoryService, 2L, 1L, "SKU-ELEC-002", 4, 5, new BigDecimal("249.00"));
                seedItem(inventoryService, 3L, 2L, "SKU-HOME-003", 50, 10, new BigDecimal("120.00"));
            }

            if (orderRepository.count() == 0) {
                CreateOrderRequest demoOrder = new CreateOrderRequest();
                demoOrder.setStoreId(1L);
                CustomerInfoDto customer = new CustomerInfoDto();
                customer.setId(1L);
                customer.setName("Sami Ben Ali");
                customer.setEmail("beginner@esprit.tn");
                customer.setPhone("+216 20 000 001");
                demoOrder.setCustomer(customer);

                OrderItemRequest item = new OrderItemRequest();
                item.setProductId(1L);
                item.setProductName("Sneakers MarketLab");
                item.setQuantity(2);
                demoOrder.setItems(List.of(item));

                DeliveryRequest delivery = new DeliveryRequest();
                delivery.setAddress("12 Avenue Habib Bourguiba");
                delivery.setCity("Tunis");
                delivery.setCountry("Tunisie");
                delivery.setCarrier("Aramex");
                demoOrder.setDelivery(delivery);
                demoOrder.setNotes("Commande de demonstration initiale");

                orderService.createOrder(demoOrder);
            }
        };
    }

    private void seedItem(InventoryService inventoryService,
                          Long productId,
                          Long storeId,
                          String sku,
                          int quantity,
                          int minimumQuantity,
                          BigDecimal unitPrice) {
        CreateInventoryRequest req = new CreateInventoryRequest();
        req.setProductId(productId);
        req.setStoreId(storeId);
        req.setSku(sku);
        req.setQuantityAvailable(quantity);
        req.setMinimumQuantity(minimumQuantity);
        req.setUnitPrice(unitPrice);
        inventoryService.createInventory(req);
    }
}
