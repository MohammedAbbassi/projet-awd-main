package com.tijara360.analytics.service;

import com.tijara360.analytics.domain.AnalyticsData;
import com.tijara360.analytics.domain.DataSource;
import com.tijara360.analytics.domain.KPI;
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
 * arrives from a peer microservice. Owns analytics_db exclusively.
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

        AnalyticsData order = new AnalyticsData("ORDER_PLACED", totalAmount, storeId);
        order.setCollectedAt(at);
        dataRepository.save(order);

        if (items != null) {
            for (ProductSale item : items) {
                AnalyticsData sold = new AnalyticsData("PRODUCT_SOLD", (double) item.quantity(), storeId);
                sold.setSourceReference(item.productName());
                sold.setCollectedAt(at);
                dataRepository.save(sold);
            }
        }

        touchDataSource("order-service", "RABBITMQ_EVENT");
        recalculateStoreKpis(storeId);
        log.debug("OrderCreated ingested for store {}", storeId);
    }

    @Transactional
    public void ingestUserRegistered(long userId) {
        dataRepository.save(new AnalyticsData("USER_REGISTERED", 1.0, null));
        touchDataSource("auth-service", "RABBITMQ_EVENT");
        recalculateGlobalKpi("TOTAL_USERS", "users");
        log.debug("UserRegistered ingested: userId={}", userId);
    }

    @Transactional
    public void ingestPostPublished(long postId, long storeId) {
        dataRepository.save(new AnalyticsData("POST_PUBLISHED", 1.0, storeId));
        touchDataSource("marketing-studio-service", "RABBITMQ_EVENT");
        recalculateStoreKpis(storeId);
        log.debug("PostPublished ingested: postId={}, storeId={}", postId, storeId);
    }

    private void recalculateStoreKpis(Long storeId) {
        if (storeId == 0) {
            return;
        }
        LocalDateTime monthStart = LocalDateTime.now()
                .withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);

        List<AnalyticsData> monthOrders = dataRepository.findAll().stream()
                .filter(d -> "ORDER_PLACED".equals(d.getDataType()))
                .filter(d -> storeId == 0 || storeId.equals(d.getStoreId()))
                .filter(d -> !d.getCollectedAt().isBefore(monthStart))
                .toList();

        double revenue = monthOrders.stream().mapToDouble(AnalyticsData::getValue).sum();
        upsertKpi(storeId, "MONTHLY_REVENUE", revenue, "TND");
        upsertKpi(storeId, "ORDER_VOLUME", (double) monthOrders.size(), "orders");
    }

    private void recalculateGlobalKpi(String metricName, String unit) {
        long users = dataRepository.findAll().stream()
                .filter(d -> "USER_REGISTERED".equals(d.getDataType()))
                .count();
        upsertKpi(null, metricName, (double) users, unit);
    }

    private void upsertKpi(Long storeId, String metricName, double value, String unit) {
        KPI kpi = kpiRepository.findByStoreIdAndMetricName(storeId, metricName)
                .orElseGet(() -> new KPI(metricName, value, unit, storeId));
        kpi.setValue(value);
        kpi.setUnit(unit);
        kpi.setCalculatedAt(LocalDateTime.now());
        kpiRepository.save(kpi);
    }

    private void touchDataSource(String serviceName, String sourceType) {
        DataSource source = dataSourceRepository.findByServiceName(serviceName)
                .orElseGet(() -> new DataSource(serviceName, sourceType));
        source.setLastSyncedAt(LocalDateTime.now());
        dataSourceRepository.save(source);
    }
}
