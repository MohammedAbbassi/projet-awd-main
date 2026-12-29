package com.tijara360.store.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tijara360.store.dto.CategoryRequest;
import com.tijara360.store.entity.Category;
import com.tijara360.store.entity.Product;
import com.tijara360.store.entity.Store;
import com.tijara360.store.repository.CategoryRepository;
import com.tijara360.store.repository.ProductRepository;
import com.tijara360.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:test_cat_ctrl;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class CategoryControllerTest {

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

    private Store store;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        storeRepository.deleteAll();
        store = storeRepository.save(new Store("Ma Boutique", "Desc", null, "seller-1"));
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void createAndListCategories_returns201And200() throws Exception {
        CategoryRequest req = new CategoryRequest("Électronique", "Appareils et gadgets");

        mockMvc.perform(post("/stores/" + store.getId() + "/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Électronique"));

        mockMvc.perform(get("/stores/" + store.getId() + "/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Électronique"));
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void updateCategory_returns200() throws Exception {
        Category cat = new Category();
        cat.setName("Ancien Nom");
        cat.setDescription("Ancienne desc");
        cat.setStore(store);
        cat = categoryRepository.save(cat);

        CategoryRequest updateReq = new CategoryRequest("Nouveau Nom", "Nouvelle desc");

        mockMvc.perform(put("/stores/" + store.getId() + "/categories/" + cat.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nouveau Nom"))
                .andExpect(jsonPath("$.description").value("Nouvelle desc"));
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void deleteCategory_unused_returns204() throws Exception {
        Category cat = new Category();
        cat.setName("À supprimer");
        cat.setStore(store);
        cat = categoryRepository.save(cat);

        mockMvc.perform(delete("/stores/" + store.getId() + "/categories/" + cat.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void deleteCategory_usedByProduct_returns409() throws Exception {
        Category cat = new Category();
        cat.setName("Utilisée");
        cat.setStore(store);
        cat = categoryRepository.save(cat);

        Product p = new Product();
        p.setTitle("Laptop");
        p.setPrice(new BigDecimal("1999.90"));
        p.setStore(store);
        p.setCategory(cat);
        productRepository.save(p);

        mockMvc.perform(delete("/stores/" + store.getId() + "/categories/" + cat.getId()))
                .andExpect(status().isConflict());
    }
}