package com.tijara360.store.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tijara360.store.dto.ProductRequest;
import com.tijara360.store.dto.ProductUpdateRequest;
import com.tijara360.store.entity.Category;
import com.tijara360.store.entity.Product;
import com.tijara360.store.entity.Store;
import com.tijara360.store.repository.CategoryRepository;
import com.tijara360.store.repository.ProductRepository;
import com.tijara360.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:test_prod_ctrl;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    private Store store;
    private Category category;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        storeRepository.deleteAll();

        store = storeRepository.save(new Store("Boutique Principale", "Desc", null, "seller-1"));
        Category cat = new Category();
        cat.setName("Informatique");
        cat.setStore(store);
        category = categoryRepository.save(cat);
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void createProduct_valid_returns201() throws Exception {
        ProductRequest req = new ProductRequest(
                "Ordinateur portable",
                new BigDecimal("2499.90"),
                category.getId(),
                "PC pro",
                "https://example.com/pc.jpg"
        );

        mockMvc.perform(post("/stores/" + store.getId() + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Ordinateur portable"))
                .andExpect(jsonPath("$.price").value(2499.90))
                .andExpect(jsonPath("$.categoryId").value(category.getId()));
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void createProduct_invalidPrice_returns400() throws Exception {
        ProductRequest req = new ProductRequest(
                "Produit invalide",
                new BigDecimal("-10.00"),
                category.getId(),
                "Desc",
                null
        );

        mockMvc.perform(post("/stores/" + store.getId() + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void createProduct_categoryFromAnotherStore_returns404() throws Exception {
        Store otherStore = storeRepository.save(new Store("Autre Boutique", "Desc", null, "seller-1"));
        Category otherCat = new Category();
        otherCat.setName("Autre Catégorie");
        otherCat.setStore(otherStore);
        otherCat = categoryRepository.save(otherCat);

        ProductRequest req = new ProductRequest(
                "Produit croisé",
                new BigDecimal("100.00"),
                otherCat.getId(),
                "Desc",
                null
        );

        mockMvc.perform(post("/stores/" + store.getId() + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void updateProduct_asOwner_returns200() throws Exception {
        Product saved = saveProduct("Ancien titre", new BigDecimal("50.00"));
        ProductUpdateRequest req = new ProductUpdateRequest(
                "Nouveau titre",
                new BigDecimal("75.50"),
                "ACTIVE",
                category.getId(),
                "Nouvelle desc",
                null
        );

        mockMvc.perform(put("/products/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Nouveau titre"))
                .andExpect(jsonPath("$.price").value(75.50));
    }

    @Test
    @WithMockUser(username = "other-seller", roles = "SELLER")
    void updateProduct_asNonOwner_returns403() throws Exception {
        Product saved = saveProduct("Produit protégé", new BigDecimal("50.00"));
        ProductUpdateRequest req = new ProductUpdateRequest(
                "Piraté",
                new BigDecimal("1.00"),
                "ACTIVE",
                null,
                null,
                null
        );

        mockMvc.perform(put("/products/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void deleteProduct_asOwner_returns204() throws Exception {
        Product saved = saveProduct("À supprimer", new BigDecimal("25.00"));

        mockMvc.perform(delete("/products/" + saved.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/products/" + saved.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "user-1", roles = "USER")
    void getNonExistentProduct_returns404() throws Exception {
        mockMvc.perform(get("/products/999999"))
                .andExpect(status().isNotFound());
    }

    private Product saveProduct(String title, BigDecimal price) {
        Product p = new Product();
        p.setTitle(title);
        p.setPrice(price);
        p.setStore(store);
        p.setCategory(category);
        return productRepository.save(p);
    }
}