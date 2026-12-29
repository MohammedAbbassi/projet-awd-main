package com.tijara360.analytics.service;

import com.tijara360.analytics.entity.AnalyticsData;
import com.tijara360.analytics.entity.DataSource;
import com.tijara360.analytics.entity.KPI;
import com.tijara360.analytics.repository.AnalyticsDataRepository;
import com.tijara360.analytics.repository.DataSourceRepository;
import com.tijara360.analytics.repository.KPIRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Writes raw analytics rows and recalculates KPIs whenever a business event
 * arrives from a peer microservice. Owns analytics_db exclusively (SOP-102).
 */
@Service
public class EventIngestionService {

    private static final Logger log = LoggerFactory.getLogger(EventIngestionService.class);

    private final AnalyticsDataRepository dataRepository;
    private final KPIRepository kpiRepository;
    private final DataSourceRepository dataSourceRepository;

    public EventIngestionService(AnalyticsDataRepository dataRepository,
                                 KPIRepository kpiRepository,
                                 DataSourceRepository dataSourceRepository) {
        this.dataRepository = dataRepository;
        this.kpiRepository = kpiRepository;
        this.dataSourceRepository = dataSourceRepository;
    }

    /** One sold product line extracted from an OrderCreated event. */
    public record ProductSale(String productName, int quantity, double unitPrice) {
    }

    @Transactional
    public void ingestOrderCreated(long storeId, double totalAmount,
                                   List<ProductSale> items, LocalDateTime occurredAt) {
        LocalDateTime at = occurredAt != null ? occurredAt : LocalDateTime.now();
        Long store = storeId > 0 ? storeId : null;
        DataSource source = touchDataSource("order-service", "RABBITMQ_EVENT", null);

        saveData(source, "ORDER_PLACED", totalAmount, store, null, null, at);

        if (items != null) {
            for (ProductSale item : items) {
                String product = (item.productName() == null || item.productName().isBlank())
                        ? "unknown" : item.productName();
                saveData(source, "PRODUCT_SOLD", (double) item.quantity(), store, null, product, at);
                saveData(source, "PRODUCT_REVENUE",
                        item.quantity() * item.unitPrice(), store, null, product, at);
            }
        }

        recalculateStoreKpis(store);
        log.debug("OrderCreated ingested for store {}", store);
    }

    @Transactional
    public void ingestUserRegistered(long userId, String email, LocalDateTime occurredAt) {
        LocalDateTime at = occurredAt != null ? occurredAt : LocalDateTime.now();
        DataSource source = touchDataSource("auth-service", "RABBITMQ_EVENT", null);
        String reference = (email != null && !email.isBlank()) ? email : String.valueOf(userId);
        saveData(source, "USER_REGISTERED", 1.0, null, null, reference, at);
        recalculateGlobalKpi("TOTAL_USERS", "USER_REGISTERED", "users");
        log.debug("UserRegistered ingested: userId={}", userId);
    }

    @Transactional
    public void ingestPostPublished(long postId, long storeId, String platform,
                                    Double reach, LocalDateTime occurredAt) {
        LocalDateTime at = occurredAt != null ? occurredAt : LocalDateTime.now();
        Long store = storeId > 0 ? storeId : null;
        DataSource source = touchDataSource("marketing-studio-service", "RABBITMQ_EVENT", null);
        String reference = (platform != null && !platform.isBlank())
                ? platform : String.valueOf(postId);

        saveData(source, "POST_PUBLISHED", 1.0, store, null, reference, at);
        if (reach != null && reach > 0) {
            saveData(source, "SOCIAL_REACH", reach, store, null, reference, at);
        }

        if (store != null) {
            recalculateStoreKpis(store);
        } else {
            recalculateGlobalKpi("TOTAL_POSTS", "POST_PUBLISHED", "posts");
        }
        log.debug("PostPublished ingested: postId={}, storeId={}", postId, store);
    }

    /**
     * Handles ProjectCreated emitted by the Startup Builder Service.
     * Creates a tracking {@link DataSource} (with a scalar {@code projectId},
     * never a cross-database foreign key) and records the project metric.
     */
    @Transactional
    public void ingestProjectCreated(long projectId, Long ownerId, String projectName,
                                     LocalDateTime occurredAt) {
        LocalDateTime at = occurredAt != null ? occurredAt : LocalDateTime.now();
        DataSource source = touchDataSource("startup-service", "RABBITMQ_EVENT", projectId);
        saveData(source, "PROJECT_CREATED", 1.0, null, projectId, projectName, at);
        recalculateGlobalKpi("TOTAL_PROJECTS", "PROJECT_CREATED", "projects");
        log.debug("ProjectCreated ingested: projectId={}, ownerId={}", projectId, ownerId);
    }

    private void saveData(DataSource source, String dataType, double value, Long storeId,
                          Long projectId, String reference, LocalDateTime at) {
        AnalyticsData row = new AnalyticsData(dataType, value, storeId);
        row.setCollectedAt(at);
        row.setProjectId(projectId);
        row.setSourceReference(reference);
        row.setDataSource(source);
        dataRepository.save(row);
    }

    private void recalculateStoreKpis(Long storeId) {
        if (storeId == null) {
            return;
        }
        LocalDateTime monthStart = LocalDateTime.now()
                .withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);

        List<AnalyticsData> monthOrders = dataRepository
                .findByDataTypeAndStoreIdAndCollectedAtAfter("ORDER_PLACED", storeId, monthStart);
        double revenue = monthOrders.stream().mapToDouble(AnalyticsData::getValue).sum();
        upsertKpi(storeId, "MONTHLY_REVENUE", revenue, "TND");
        upsertKpi(storeId, "ORDER_VOLUME", (double) monthOrders.size(), "orders");

        long posts = dataRepository
                .findByDataTypeAndStoreIdAndCollectedAtAfter("POST_PUBLISHED", storeId, monthStart)
                .size();
        upsertKpi(storeId, "MONTHLY_POSTS", (double) posts, "posts");
    }

    private void recalculateGlobalKpi(String metricName, String dataType, String unit) {
        long count = dataRepository.countByDataType(dataType);
        upsertKpi(null, metricName, (double) count, unit);
    }

    private void upsertKpi(Long storeId, String metricName, double value, String unit) {
        KPI kpi = (storeId == null
                ? kpiRepository.findFirstByReportIsNullAndStoreIdIsNullAndNameOrderByIdDesc(metricName)
                : kpiRepository.findFirstByReportIsNullAndStoreIdAndNameOrderByIdDesc(storeId, metricName))
                .orElseGet(() -> new KPI(metricName, value, unit, storeId));
        kpi.setValue(value);
        kpi.setUnit(unit);
        kpi.setCalculatedAt(LocalDateTime.now());
        kpiRepository.save(kpi);
    }

    private DataSource touchDataSource(String serviceName, String sourceType, Long projectId) {
        DataSource source = (projectId == null
                ? dataSourceRepository.findFirstByServiceNameAndProjectIdIsNull(serviceName)
                : dataSourceRepository.findFirstByServiceNameAndProjectId(serviceName, projectId))
                .orElseGet(() -> new DataSource(serviceName, sourceType, projectId));
        source.setLastSyncDate(LocalDateTime.now());
        return dataSourceRepository.save(source);
    }
}
