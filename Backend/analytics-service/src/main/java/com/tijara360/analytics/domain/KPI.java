package com.tijara360.analytics.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Calculated performance indicator: metric name, double-precision value,
 * measurement unit and calculation timestamp.
 */
@Entity
@Table(name = "kpis", uniqueConstraints = {
        @UniqueConstraint(name = "uk_kpi_store_metric", columnNames = {"store_id", "metric_name"})
})
public class KPI {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "metric_name", nullable = false)
    private String metricName;

    @Column(nullable = false)
    private Double value;

    @Column(nullable = false)
    private String unit;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt = LocalDateTime.now();

    @Column(name = "store_id")
    private Long storeId;

    public KPI() {
    }

    public KPI(String metricName, Double value, String unit, Long storeId) {
        this.metricName = metricName;
        this.value = value;
        this.unit = unit;
        this.storeId = storeId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMetricName() {
        return metricName;
    }

    public void setMetricName(String metricName) {
        this.metricName = metricName;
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

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }
}
