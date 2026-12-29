package com.tijara360.store.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tijara360.store.dto.StoreRequest;
import com.tijara360.store.entity.Store;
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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:test_store_ctrl;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class StoreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    @BeforeEach
    void setUp() {
        storeRepository.deleteAll();
    }

    @Test
    void createStore_withoutAuth_returns401() throws Exception {
        StoreRequest req = new StoreRequest("Ma Boutique", "Description", "https://example.com/logo.png");
        mockMvc.perform(post("/stores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "user-1", roles = "USER")
    void createStore_asPlainUser_returns403() throws Exception {
        StoreRequest req = new StoreRequest("Ma Boutique", "Description", null);
        mockMvc.perform(post("/stores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void createAndListStores_asSeller_returns201And200() throws Exception {
        StoreRequest req = new StoreRequest("Tech Store", "High-tech", "https://example.com/tech.png");

        mockMvc.perform(post("/stores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tech Store"))
                .andExpect(jsonPath("$.ownerId").value("seller-1"));

        mockMvc.perform(get("/stores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Tech Store"));
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void updateStore_asOwner_returns200() throws Exception {
        Store saved = storeRepository.save(new Store("Old Name", "Old Desc", null, "seller-1"));
        StoreRequest updateReq = new StoreRequest("New Name", "New Desc", "https://example.com/new.png");

        mockMvc.perform(put("/stores/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New Name"))
                .andExpect(jsonPath("$.description").value("New Desc"))
                .andExpect(jsonPath("$.imageUrl").value("https://example.com/new.png"));
    }

    @Test
    @WithMockUser(username = "other-seller", roles = "SELLER")
    void updateStore_asNonOwner_returns403() throws Exception {
        Store saved = storeRepository.save(new Store("Protected Store", "Desc", null, "seller-1"));
        StoreRequest updateReq = new StoreRequest("Hacked", "Desc", null);

        mockMvc.perform(put("/stores/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "seller-1", roles = "SELLER")
    void deleteStore_asOwner_returns204() throws Exception {
        Store saved = storeRepository.save(new Store("Temp Store", "Desc", null, "seller-1"));

        mockMvc.perform(delete("/stores/" + saved.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/stores/" + saved.getId()))
                .andExpect(status().isNotFound());
    }
}