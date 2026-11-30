package com.tijara360.analytics.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Granular raw data metric: data type, numeric value and collection timestamp.
 */
@Entity
@Table(name = "analytics_data", indexes = {
        @Index(name = "idx_analytics_data_type_time", columnList = "data_type, collected_at")
})
public class AnalyticsData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "data_type", nullable = false)
    private String dataType;

    @Column(nullable = false)
    private Double value;

    @Column(name = "collected_at", nullable = false)
    private LocalDateTime collectedAt = LocalDateTime.now();

    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "source_reference")
    private String sourceReference;

    public AnalyticsData() {
    }

    public AnalyticsData(String dataType, Double value, Long storeId) {
        this.dataType = dataType;
        this.value = value;
        this.storeId = storeId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public Double getValue() {
        return value;
    }

    public void setValue(Double value) {
        this.value = value;
    }

    public LocalDateTime getCollectedAt() {
        return collectedAt;
    }

    public void setCollectedAt(LocalDateTime collectedAt) {
        this.collectedAt = collectedAt;
    }

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public String getSourceReference() {
        return sourceReference;
    }

    public void setSourceReference(String sourceReference) {
        this.sourceReference = sourceReference;
    }
}
