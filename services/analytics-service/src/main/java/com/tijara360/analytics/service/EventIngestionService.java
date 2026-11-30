package com.tijara360.analytics.service;

import com.tijara360.analytics.domain.AnalyticsData;
import com.tijara360.analytics.domain.DataSource;
import com.tijara360.analytics.domain.KPI;
import com.tijara360.analytics.dto.Events;
import com.tijara360.analytics.repository.AnalyticsDataRepository;
import com.tijara360.analytics.repository.DataSourceRepository;
import com.tijara360.analytics.repository.KPIRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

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

    @Transactional
    public void ingestOrderCreated(Events.OrderCreated event) {
        dataRepository.save(new AnalyticsData(
                "ORDER_PLACED", event.totalAmount(), event.storeId()));

        if (event.items() != null) {
            for (Events.OrderItem item : event.items()) {
                AnalyticsData sold = new AnalyticsData(
                        "PRODUCT_SOLD", (double) item.quantity(), event.storeId());
                sold.setSourceReference(item.productName());
                sold.setCollectedAt(event.occurredAt() != null ? event.occurredAt() : LocalDateTime.now());
                dataRepository.save(sold);
            }
        }

        touchDataSource("order-service", "RABBITMQ_EVENT");
        recalculateStoreKpis(event.storeId());
        log.debug("OrderCreated ingested for store {}", event.storeId());
    }

    @Transactional
    public void ingestUserRegistered(Events.UserRegistered event) {
        dataRepository.save(new AnalyticsData("USER_REGISTERED", 1.0, null));
        touchDataSource("auth-service", "RABBITMQ_EVENT");
        recalculateGlobalKpi("TOTAL_USERS", "users");
        log.debug("UserRegistered ingested: userId={}", event.userId());
    }

    @Transactional
    public void ingestPostPublished(Events.PostPublished event) {
        dataRepository.save(new AnalyticsData("POST_PUBLISHED", 1.0, event.storeId()));
        touchDataSource("marketing-studio-service", "RABBITMQ_EVENT");
        recalculateStoreKpis(event.storeId());
        log.debug("PostPublished ingested: postId={}", event.postId());
    }

    private void recalculateStoreKpis(Long storeId) {
        if (storeId == null) {
            return;
        }
        LocalDateTime monthStart = LocalDateStart.monthStart();

        double revenue = dataRepository.findAll().stream()
                .filter(d -> "ORDER_PLACED".equals(d.getDataType()))
                .filter(d -> storeId.equals(d.getStoreId()))
                .filter(d -> !d.getCollectedAt().isBefore(monthStart))
                .mapToDouble(AnalyticsData::getValue)
                .sum();
        long orders = dataRepository.findAll().stream()
                .filter(d -> "ORDER_PLACED".equals(d.getDataType()))
                .filter(d -> storeId.equals(d.getStoreId()))
                .filter(d -> !d.getCollectedAt().isBefore(monthStart))
                .count();

        upsertKpi(storeId, "MONTHLY_REVENUE", revenue, "TND");
        upsertKpi(storeId, "ORDER_VOLUME", (double) orders, "orders");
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

    /** Small helper to keep month-start calculation in one place. */
    static final class LocalDateStart {
        private LocalDateStart() {
        }

        static LocalDateTime monthStart() {
            return LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        }
    }
}
