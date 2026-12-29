package com.tijara360.store.service;

import com.tijara360.store.config.RabbitConfig;
import com.tijara360.store.dto.ProductRequest;
import com.tijara360.store.dto.ProductResponse;
import com.tijara360.store.entity.Category;
import com.tijara360.store.entity.Product;
import com.tijara360.store.entity.Store;
import com.tijara360.store.event.ProductCreatedEvent;
import com.tijara360.store.repository.CategoryRepository;
import com.tijara360.store.repository.ProductRepository;
import com.tijara360.store.repository.StoreRepository;
import com.tijara360.store.security.StoreSecurityService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private RabbitTemplate rabbitTemplate;
    @Mock
    private StoreSecurityService storeSecurity;

    @InjectMocks
    private ProductService productService;

    @Test
    void create_publishesProductCreatedEventToRabbitMQ() {
        Store store = new Store("Boutique", "Desc", null, "seller-1");
        Category category = new Category();
        category.setName("Cat");
        category.setStore(store);

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findByIdAndStoreId(10L, 1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductRequest req = new ProductRequest("Clavier", new BigDecimal("199.00"), 10L, "Mécanique", null);
        ProductResponse res = productService.create(1L, req);

        assertEquals("Clavier", res.title());
        assertEquals(new BigDecimal("199.00"), res.price());

        ArgumentCaptor<ProductCreatedEvent> eventCaptor = ArgumentCaptor.forClass(ProductCreatedEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitConfig.EXCHANGE),
                eq(RabbitConfig.PRODUCT_CREATED_KEY),
                eventCaptor.capture()
        );
        ProductCreatedEvent published = eventCaptor.getValue();
        assertEquals("ProductCreated", published.type());
        assertEquals(1L, published.payload().storeId());
        assertEquals(new BigDecimal("199.00"), published.payload().price());
    }

    @Test
    void create_whenRabbitFails_stillReturnsSavedProduct() {
        Store store = new Store("Boutique", "Desc", null, "seller-1");
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new AmqpException("Broker down"))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

        ProductRequest req = new ProductRequest("Souris", new BigDecimal("49.90"), null, null, null);
        ProductResponse res = productService.create(1L, req);

        assertEquals("Souris", res.title());
    }

    @Test
    void create_withCategoryFromOtherStore_throwsNotFound() {
        Store store = new Store("Boutique", "Desc", null, "seller-1");
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.findByIdAndStoreId(99L, 1L)).thenReturn(Optional.empty());

        ProductRequest req = new ProductRequest("Écran", new BigDecimal("399.00"), 99L, null, null);
        assertThrows(NotFoundException.class, () -> productService.create(1L, req));
        verify(productRepository, never()).save(any());
    }

    @Test
    void getById_notFound_throwsNotFound() {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> productService.getById(404L));
    }

    @Test
    void productCreatedEvent_serializesToExpectedJsonEnvelope() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        ProductCreatedEvent event = ProductCreatedEvent.of(42L, 7L, new BigDecimal("149.90"));

        Message message = converter.toMessage(event, new MessageProperties());
        String json = new String(message.getBody(), StandardCharsets.UTF_8);

        assertTrue(json.contains("\"type\":\"ProductCreated\""));
        assertTrue(json.contains("\"productId\":42"));
        assertTrue(json.contains("\"storeId\":7"));
        assertTrue(json.contains("\"price\":149.90"));
        assertTrue(json.contains("\"eventId\""));
        assertTrue(json.contains("\"occurredAt\""));
    }
}