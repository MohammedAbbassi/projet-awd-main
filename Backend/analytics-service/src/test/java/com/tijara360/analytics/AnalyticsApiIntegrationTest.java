package com.tijara360.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tijara360.analytics.client.StartupClient;
import com.tijara360.analytics.entity.AnalyticsReport;
import com.tijara360.analytics.entity.Dashboard;
import com.tijara360.analytics.entity.KPI;
import com.tijara360.analytics.listener.BusinessEventListeners;
import com.tijara360.analytics.listener.ProjectCreatedListener;
import com.tijara360.analytics.repository.AnalyticsDataRepository;
import com.tijara360.analytics.repository.AnalyticsReportRepository;
import com.tijara360.analytics.repository.DashboardRepository;
import com.tijara360.analytics.repository.DataSourceRepository;
import com.tijara360.analytics.repository.KPIRepository;
import com.tijara360.analytics.service.EventIngestionService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnalyticsApiIntegrationTest {

    private static final String SECRET =
            "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EventIngestionService ingestionService;
    @Autowired
    private ProjectCreatedListener projectCreatedListener;
    @Autowired
    private BusinessEventListeners businessEventListeners;
    @Autowired
    private AnalyticsDataRepository dataRepository;
    @Autowired
    private AnalyticsReportRepository reportRepository;
    @Autowired
    private KPIRepository kpiRepository;
    @Autowired
    private DataSourceRepository dataSourceRepository;
    @Autowired
    private DashboardRepository dashboardRepository;

    @MockBean
    private StartupClient startupClient;

    @BeforeEach
    void cleanDatabase() {
        kpiRepository.deleteAll();
        reportRepository.deleteAll();
        dataRepository.deleteAll();
        dataSourceRepository.deleteAll();
        dashboardRepository.deleteAll();
    }

    // --- Security (SOP-105) --------------------------------------------------

    @Test
    void dashboardWithoutTokenReturns401ProblemDetail() throws Exception {
        mockMvc.perform(get("/analytics/dashboard").param("storeId", "1"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.type").exists())
                .andExpect(jsonPath("$.detail").exists())
                .andExpect(jsonPath("$.instance").value("/analytics/dashboard"));
    }

    @Test
    void invalidTokenIsRejectedEvenWithGatewayHeaders() throws Exception {
        mockMvc.perform(get("/analytics/dashboard")
                        .header("Authorization", "Bearer not-a-jwt")
                        .header("X-User-Id", "7")
                        .header("X-User-Roles", "ROLE_ADMIN"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void gatewayHeadersWithoutBearerTokenAreRejected() throws Exception {
        // The gateway does not validate JWT for analytics, so unverified identity
        // headers must never be trusted (prevents role spoofing).
        mockMvc.perform(get("/analytics/dashboard")
                        .header("X-User-Id", "7")
                        .header("X-User-Roles", "ROLE_ADMIN"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validJwtWithUserRoleIsAccepted() throws Exception {
        mockMvc.perform(get("/analytics/dashboard")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("MONTH"))
                .andExpect(jsonPath("$.revenue").value(0.0))
                .andExpect(jsonPath("$.orders").value(0));
    }

    @Test
    void validJwtWithSellerRoleIsAccepted() throws Exception {
        mockMvc.perform(get("/analytics/dashboard")
                        .header("Authorization", "Bearer " + token("ROLE_SELLER")))
                .andExpect(status().isOk());
    }

    // --- Dashboard & sales (SOP-101) ----------------------------------------

    @Test
    void dashboardAggregatesIngestedOrderMetrics() throws Exception {
        ingestionService.ingestOrderCreated(1L, 250.0,
                List.of(new EventIngestionService.ProductSale("Mug", 2, 50.0)),
                LocalDateTime.now());

        mockMvc.perform(get("/analytics/dashboard")
                        .param("storeId", "1")
                        .param("period", "MONTH")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revenue").value(250.0))
                .andExpect(jsonPath("$.orders").value(1))
                .andExpect(jsonPath("$.topProducts[0].productName").value("Mug"))
                .andExpect(jsonPath("$.topProducts[0].quantitySold").value(2))
                .andExpect(jsonPath("$.topProducts[0].revenue").value(100.0));
    }

    @Test
    void dashboardRejectsInvalidPeriod() throws Exception {
        mockMvc.perform(get("/analytics/dashboard")
                        .param("storeId", "1")
                        .param("period", "FORTNIGHT")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void salesSeriesReturnsPeriodOrdersRevenuePoints() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        ingestionService.ingestOrderCreated(2L, 100.0, List.of(), now);
        ingestionService.ingestOrderCreated(2L, 200.0, List.of(), now);

        LocalDate today = LocalDate.now();
        mockMvc.perform(get("/analytics/sales")
                        .param("from", today.toString())
                        .param("to", today.toString())
                        .param("groupBy", "DAY")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].period").value(today.toString()))
                .andExpect(jsonPath("$[0].orders").value(2))
                .andExpect(jsonPath("$[0].revenue").value(300.0));
    }

    @Test
    void salesSeriesRejectsInvalidDateRange() throws Exception {
        mockMvc.perform(get("/analytics/sales")
                        .param("from", "2026-12-31")
                        .param("to", "2026-12-01")
                        .param("groupBy", "DAY")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Bad Request"));

        mockMvc.perform(get("/analytics/sales")
                        .param("from", "not-a-date")
                        .param("to", "2026-12-31")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isBadRequest());
    }

    // --- Reports (SOP-101) ---------------------------------------------------

    @Test
    void reportLifecycleReturns202ThenCompletedReportWithKpis() throws Exception {
        when(startupClient.listProjects()).thenReturn(List.of(
                Map.of("id", 1, "name", "Atlas"),
                Map.of("id", 2, "name", "Boreal")));

        MvcResult accepted = mockMvc.perform(post("/reports")
                        .header("Authorization", "Bearer " + token("ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"SUMMARY\",\"period\":\"MONTHLY\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.reportId").isNumber())
                .andExpect(jsonPath("$.status").value("PROCESSING"))
                .andReturn();

        JsonNode acceptedJson = objectMapper.readTree(accepted.getResponse().getContentAsString());
        long reportId = acceptedJson.get("reportId").asLong();

        JsonNode report = null;
        for (int attempt = 0; attempt < 60; attempt++) {
            MvcResult result = mockMvc.perform(get("/reports/" + reportId)
                            .header("Authorization", "Bearer " + token("ROLE_USER")))
                    .andExpect(status().isOk())
                    .andReturn();
            report = objectMapper.readTree(result.getResponse().getContentAsString());
            if ("COMPLETED".equals(report.path("status").asText())) {
                break;
            }
            Thread.sleep(100);
        }

        assertThat(report).isNotNull();
        assertThat(report.get("reportId").asLong()).isEqualTo(reportId);
        assertThat(report.get("title").asText()).contains("SUMMARY");
        assertThat(report.get("type").asText()).isEqualTo("SUMMARY");
        assertThat(report.get("generatedAt").isNull()).isFalse();
        assertThat(report.get("exportFormat").asText()).isEqualTo("JSON");
        assertThat(report.get("kpis").isArray()).isTrue();
        assertThat(report.get("kpis").size()).isGreaterThanOrEqualTo(4);

        boolean hasProjectsKpi = false;
        for (JsonNode kpi : report.get("kpis")) {
            if ("TOTAL_PROJECTS".equals(kpi.get("name").asText())) {
                hasProjectsKpi = true;
                assertThat(kpi.get("value").asDouble()).isEqualTo(2.0);
                assertThat(kpi.get("unit").asText()).isEqualTo("projects");
            }
        }
        assertThat(hasProjectsKpi).isTrue();
    }

    @Test
    void reportValidationAndNotFoundReturnProblemDetails() throws Exception {
        mockMvc.perform(post("/reports")
                        .header("Authorization", "Bearer " + token("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"SUMMARY\",\"period\":\"HOURLY\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/reports/999999")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Report 999999 not found"));
    }

    // --- CRUD: reports, dashboards, metrics ----------------------------------

    @Test
    void reportCrudListUpdateDelete() throws Exception {
        AnalyticsReport saved = reportRepository.save(
                new AnalyticsReport("Initial report", AnalyticsReport.ReportType.SUMMARY, "MONTHLY"));
        long reportId = saved.getId();

        mockMvc.perform(get("/reports")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reportId").value(reportId))
                .andExpect(jsonPath("$[0].title").value("Initial report"));

        mockMvc.perform(put("/reports/" + reportId)
                        .header("Authorization", "Bearer " + token("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated report\",\"type\":\"SALES\",\"period\":\"WEEKLY\",\"exportFormat\":\"PDF\",\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated report"))
                .andExpect(jsonPath("$.type").value("SALES"))
                .andExpect(jsonPath("$.period").value("WEEKLY"))
                .andExpect(jsonPath("$.exportFormat").value("PDF"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/reports")
                        .param("status", "COMPLETED")
                        .param("type", "SALES")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reportId").value(reportId));

        mockMvc.perform(delete("/reports/" + reportId)
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/reports/" + reportId)
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void dashboardCrudLifecycle() throws Exception {
        MvcResult created = mockMvc.perform(post("/dashboards")
                        .header("Authorization", "Bearer " + token("ROLE_SELLER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Boutique Kairouan\",\"storeId\":7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Boutique Kairouan"))
                .andExpect(jsonPath("$.storeId").value(7))
                .andExpect(jsonPath("$.reportCount").value(0))
                .andReturn();
        long dashboardId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/dashboards")
                        .param("storeId", "7")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(dashboardId));

        mockMvc.perform(put("/dashboards/" + dashboardId)
                        .header("Authorization", "Bearer " + token("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Boutique Tunis\",\"storeId\":8}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Boutique Tunis"))
                .andExpect(jsonPath("$.storeId").value(8));

        mockMvc.perform(delete("/dashboards/" + dashboardId)
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/dashboards/" + dashboardId)
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void metricCrudLifecycle() throws Exception {
        Dashboard dashboard = dashboardRepository.save(new Dashboard("Main", 1L));
        AnalyticsReport report = new AnalyticsReport("Report", AnalyticsReport.ReportType.KPI, "MONTHLY");
        report.setDashboard(dashboard);
        report = reportRepository.save(report);

        MvcResult created = mockMvc.perform(post("/metrics")
                        .header("Authorization", "Bearer " + token("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"TOTAL_REVENUE\",\"value\":128400.0,\"unit\":\"TND\",\"storeId\":1,\"reportId\":" + report.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("TOTAL_REVENUE"))
                .andExpect(jsonPath("$.value").value(128400.0))
                .andExpect(jsonPath("$.reportId").value(report.getId()))
                .andReturn();
        long metricId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/metrics")
                        .param("reportId", String.valueOf(report.getId()))
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(metricId));

        mockMvc.perform(put("/metrics/" + metricId)
                        .header("Authorization", "Bearer " + token("ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"TOTAL_ORDERS\",\"value\":312.0,\"unit\":\"orders\",\"storeId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("TOTAL_ORDERS"))
                .andExpect(jsonPath("$.value").value(312.0))
                .andExpect(jsonPath("$.reportId").doesNotExist());

        mockMvc.perform(delete("/metrics/" + metricId)
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/metrics/" + metricId)
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void crudEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/reports")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/dashboards")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/metrics")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/dashboards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"No auth\"}"))
                .andExpect(status().isUnauthorized());
    }

    // --- RabbitMQ listeners (SOP-104) ---------------------------------------

    @Test
    void projectCreatedListenerStoresProjectDataSourceAndKpi() throws Exception {
        String body = """
                {"eventId":"evt-1","type":"ProjectCreated","occurredAt":"2026-12-25T10:15:30Z",
                 "payload":{"projectId":77,"ownerId":9,"projectName":"Atlas"}}
                """;
        projectCreatedListener.onProjectCreated(message(body));

        assertThat(dataRepository.countByDataType("PROJECT_CREATED")).isEqualTo(1);
        var sources = dataSourceRepository.findByProjectId(77L);
        assertThat(sources).hasSize(1);
        assertThat(sources.get(0).getServiceName()).isEqualTo("startup-service");
        assertThat(sources.get(0).getLastSyncDate()).isNotNull();

        var kpi = kpiRepository.findFirstByReportIsNullAndStoreIdIsNullAndNameOrderByIdDesc("TOTAL_PROJECTS");
        assertThat(kpi).isPresent();
        assertThat(kpi.get().getValue()).isEqualTo(1.0);
    }

    @Test
    void orderCreatedListenerAcceptsEnvelopeAndFlatPayloads() throws Exception {
        String envelope = """
                {"eventId":"evt-2","type":"OrderCreated","occurredAt":"%s",
                 "payload":{"orderId":5,"storeId":3,"total":120.5,
                   "items":[{"productName":"T-Shirt","quantity":3,"unitPrice":20.0}]}}
                """.formatted(Instant.now());
        businessEventListeners.onOrderCreated(message(envelope));

        // Flat teammate payload (Startup-style / no envelope), snake_case keys.
        String flat = """
                {"postId":11,"store_id":3,"platform":"INSTAGRAM","reach":420}
                """;
        businessEventListeners.onPostPublished(message(flat));

        mockMvc.perform(get("/analytics/dashboard")
                        .param("storeId", "3")
                        .param("period", "MONTH")
                        .header("Authorization", "Bearer " + token("ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revenue").value(120.5))
                .andExpect(jsonPath("$.orders").value(1))
                .andExpect(jsonPath("$.topProducts[0].productName").value("T-Shirt"));
    }

    private static Message message(String body) {
        return new Message(body.getBytes(StandardCharsets.UTF_8), new MessageProperties());
    }

    private static String token(String role) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject("merchant@tijara360.com")
                .claim("userId", 42L)
                .claim("roles", List.of(role))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3_600_000L))
                .signWith(key)
                .compact();
    }
}
