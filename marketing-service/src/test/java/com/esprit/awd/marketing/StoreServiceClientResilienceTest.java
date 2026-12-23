package com.esprit.awd.marketing;

import com.esprit.awd.marketing.config.CorrelationIdFilter;
import com.esprit.awd.marketing.dto.StoreProductSummaryDto;
import com.esprit.awd.marketing.dto.StoreSummaryDto;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.exception.UpstreamServiceException;
import com.esprit.awd.marketing.integration.StoreServiceClient;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class StoreServiceClientResilienceTest {

    private static HttpServer server;
    private static ExecutorService serverExecutor;
    private static int port;
    private static final AtomicInteger storeHits = new AtomicInteger();
    private static final AtomicReference<String> lastCorrelationId = new AtomicReference<>();
    private static final AtomicReference<String> lastAuthorization = new AtomicReference<>();

    static {
        try {
            serverExecutor = Executors.newCachedThreadPool();
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(serverExecutor);
            port = server.getAddress().getPort();
            server.createContext("/stores/", exchange -> {
                lastCorrelationId.set(exchange.getRequestHeaders().getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER));
                lastAuthorization.set(exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION));
                String path = exchange.getRequestURI().getPath();
                int hit = storeHits.incrementAndGet();

                if ("/stores/1".equals(path)) {
                    byte[] body = "{\"id\":1,\"name\":\"Boutique Atlas\",\"description\":\"Mode\",\"imageUrl\":\"https://img.tn/1.png\"}"
                            .getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(body);
                    }
                } else if ("/stores/1/products".equals(path)) {
                    byte[] body = "{\"content\":[{\"id\":101,\"name\":\"Veste Laine\",\"description\":\"Hiver\",\"price\":189.90}]}"
                            .getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(body);
                    }
                } else if ("/stores/404".equals(path)) {
                    exchange.sendResponseHeaders(404, -1);
                } else if ("/stores/500".equals(path)) {
                    exchange.sendResponseHeaders(500, -1);
                } else if ("/stores/999".equals(path)) {
                    try {
                        Thread.sleep(2200);
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }
                    exchange.sendResponseHeaders(200, -1);
                } else if ("/stores/flaky".equals(path) || "/stores/2".equals(path)) {
                    if (hit == 1) {
                        exchange.sendResponseHeaders(503, -1);
                    } else {
                        byte[] body = "{\"id\":2,\"name\":\"Boutique Retry\",\"description\":\"OK\",\"imageUrl\":null}"
                                .getBytes(StandardCharsets.UTF_8);
                        exchange.getResponseHeaders().add("Content-Type", "application/json");
                        exchange.sendResponseHeaders(200, body.length);
                        try (OutputStream os = exchange.getResponseBody()) {
                            os.write(body);
                        }
                    }
                } else {
                    exchange.sendResponseHeaders(404, -1);
                }
                exchange.close();
            });
            server.start();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:storeresiliencedb;DB_CLOSE_DELAY=-1");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("eureka.client.enabled", () -> "false");
        registry.add("marketing.seed.enabled", () -> "false");
        registry.add("marketing.scheduler.enabled", () -> "false");
        registry.add("marketing.events.rabbitmq-enabled", () -> "false");
        registry.add("spring.rabbitmq.listener.simple.auto-startup", () -> "false");
        registry.add("management.health.rabbit.enabled", () -> "false");
        registry.add("marketing.integrations.store-service.url", () -> "http://127.0.0.1:" + port);
        registry.add("marketing.integrations.store-service.discovery-enabled", () -> "false");
        registry.add("marketing.integrations.store-service.connect-timeout-ms", () -> "1000");
        registry.add("marketing.integrations.store-service.read-timeout-ms", () -> "1500");
        registry.add("marketing.store-validation.enabled", () -> "true");
        registry.add("marketing.store-validation.fail-open", () -> "false");
        registry.add("jwt.secret", () -> "test-only-hmac-sha256-secret-key-for-store-resilience-tests-2026");
    }

    @Autowired
    private StoreServiceClient storeServiceClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @AfterAll
    static void tearDownServer() {
        if (server != null) {
            server.stop(0);
        }
        if (serverExecutor != null) {
            serverExecutor.shutdownNow();
        }
    }

    @BeforeEach
    void resetState() {
        storeHits.set(0);
        lastCorrelationId.set(null);
        lastAuthorization.set(null);
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("storeService");
        cb.reset();
    }

    @Test
    void fetchesStoreAndProductsAndPropagatesCorrelationId() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "sync-corr-99");
        try {
            Optional<StoreSummaryDto> summary = storeServiceClient.getStoreSummary(1L);
            assertTrue(summary.isPresent());
            assertEquals("Boutique Atlas", summary.get().name());
            assertEquals("sync-corr-99", lastCorrelationId.get());

            List<StoreProductSummaryDto> products = storeServiceClient.getStoreProducts(1L, 0, 10);
            assertEquals(1, products.size());
            assertEquals("Veste Laine", products.get(0).name());
        } finally {
            MDC.clear();
        }
    }

    @Test
    void retriesTransient503AndDoesNotRetry404() {
        Optional<StoreSummaryDto> retried = storeServiceClient.getStoreSummary(2L);
        assertTrue(retried.isPresent());
        assertEquals("Boutique Retry", retried.get().name());
        assertEquals(2, storeHits.get());

        storeHits.set(0);
        assertThrows(ResourceNotFoundException.class, () -> storeServiceClient.validateStoreExistsIfEnabled(404L));
        assertEquals(1, storeHits.get());
    }

    @Test
    void persistentUpstreamErrorTriggersFallbackExceptionInStrictMode() {
        assertThrows(UpstreamServiceException.class, () -> storeServiceClient.validateStoreExistsIfEnabled(500L));
        assertEquals(2, storeHits.get());
    }

    @Test
    void slowResponseExceedingReadTimeoutTriggersFallback() {
        assertThrows(UpstreamServiceException.class, () -> storeServiceClient.validateStoreExistsIfEnabled(999L));
        assertEquals(2, storeHits.get());
    }

    @Test
    void circuitBreakerOpensAfterFailureThresholdAndShortCircuitsFurtherCalls() {
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("storeService");
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());

        for (int i = 0; i < 5; i++) {
            assertThrows(UpstreamServiceException.class, () -> storeServiceClient.validateStoreExistsIfEnabled(500L));
        }

        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        int hitsWhenOpened = storeHits.get();

        // While OPEN, calls must short-circuit via fallback without reaching the HTTP server
        assertThrows(UpstreamServiceException.class, () -> storeServiceClient.validateStoreExistsIfEnabled(1L));
        assertEquals(hitsWhenOpened, storeHits.get());
    }

    @Test
    void scopesAuthorizationForwardingToAllowedTargets() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer secret-jwt-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        try {
            // 127.0.0.1 is allowed by default
            assertTrue(storeServiceClient.getStoreSummary(1L).isPresent());
            assertEquals("Bearer secret-jwt-token", lastAuthorization.get());

            // Untrusted HTTP host (127.0.0.1 excluded from allowedAuthHosts) must NOT forward Bearer header
            lastAuthorization.set(null);
            StoreServiceClient restrictedClient = new StoreServiceClient(
                    RestClient.builder(),
                    RestClient.builder(),
                    "http://127.0.0.1:" + port,
                    false,
                    true,
                    false,
                    true,
                    "store-service"
            );
            assertTrue(restrictedClient.getStoreSummary(1L).isPresent());
            assertNull(lastAuthorization.get());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }
}
