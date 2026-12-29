package com.esprit.awd.marketing;

import com.esprit.awd.marketing.repository.MarketingCampaignRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:marketingnotokendb;DB_CLOSE_DELAY=-1",
        "eureka.client.enabled=false",
        "marketing.seed.enabled=false",
        "marketing.scheduler.enabled=false",
        "marketing.events.rabbitmq-enabled=false",
        "app.security.enabled=false",
        "app.security.default-user=seller@esprit.tn"
})
class DirectNoTokenSecurityTest {

    @TestConfiguration
    static class TestRabbitStubConfig {
        @Bean
        @Primary
        RabbitTemplate noOpRabbitTemplate(ConnectionFactory connectionFactory) {
            return new RabbitTemplate(connectionFactory) {
                @Override
                public void convertAndSend(String exchange, String routingKey, Object object) {
                    // no-op for direct test context
                }
            };
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MarketingCampaignRepository campaignRepository;

    @BeforeEach
    void clean() {
        campaignRepository.deleteAll();
    }

    @Test
    void shouldAllowDirectSwaggerCallsWithoutTokenWhenSecurityDisabled() throws Exception {
        String payload = """
                {
                  "name": "Campagne Directe Sans Token",
                  "channel": "INSTAGRAM",
                  "objective": "Test direct Swagger 8088",
                  "budget": 500,
                  "status": "ACTIVE"
                }
                """;

        mockMvc.perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Campagne Directe Sans Token"))
                .andExpect(jsonPath("$.ownerEmail").value("seller@esprit.tn"));

        mockMvc.perform(get("/api/v1/campaigns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
