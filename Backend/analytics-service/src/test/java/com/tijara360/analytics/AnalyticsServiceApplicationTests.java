package com.tijara360.analytics;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AnalyticsServiceApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the full Spring context (JPA, Security, Rabbit topology,
        // OpenFeign client, SpringDoc) starts without errors.
    }
}
