package com.tijara360.analytics.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Key Performance Indicator metric.
 * <p>
 * Every generated report owns its KPIs through {@code report_id}. The
 * {@code store_id} column is only used for the rolling per-store KPI cache
 * maintained when domain events are ingested (report-scoped KPIs leave it null).
 */
@Entity
@Table(name = "kpis", indexes = {
        @Index(name = "idx_kpi_report", columnList = "report_id"),
        @Index(name = "idx_kpi_store_name", columnList = "store_id, name")
})
public class KPI {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "`value`", nullable = false)
    private Double value;

    @Column(nullable = false)
    private String unit;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id")
    private AnalyticsReport report;

    /** Rolling KPI cache key: merchant store id, or null for platform-wide KPIs. */
    @Column(name = "store_id")
    private Long storeId;

    public KPI() {
    }

    public KPI(String name, Double value, String unit, Long storeId) {
        this.name = name;
        this.value = value;
        this.unit = unit;
        this.storeId = storeId;
    }

    public KPI(String name, Double value, String unit) {
        this(name, value, unit, null);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Double getValue() {
        return value;
    }

    public void setValue(Double value) {
        this.value = value;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public LocalDateTime getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(LocalDateTime calculatedAt) {
        this.calculatedAt = calculatedAt;
    }

    public AnalyticsReport getReport() {
        return report;
    }

    public void setReport(AnalyticsReport report) {
        this.report = report;
    }

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }
}
