package com.tijara360.analytics.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Processed raw data record used to calculate KPIs.
 * <p>
 * {@code projectId} is a plain scalar reference to the Startup Builder bounded
 * context: the two services never share a database or a foreign key (SOP-102).
 */
@Entity
@Table(name = "analytics_data", indexes = {
        @Index(name = "idx_analytics_data_type_time", columnList = "data_type, collected_at"),
        @Index(name = "idx_analytics_data_store", columnList = "store_id")
})
public class AnalyticsData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "data_type", nullable = false)
    private String dataType;

    @Column(name = "`value`", nullable = false)
    private Double value;

    @Column(name = "collected_at", nullable = false)
    private LocalDateTime collectedAt = LocalDateTime.now();

    @Column(name = "store_id")
    private Long storeId;

    /** Scalar cross-service reference to startup_db.StartupProject.id (no FK). */
    @Column(name = "project_id")
    private Long projectId;

    /** Product name, user id, project name... depending on the data type. */
    @Column(name = "source_reference")
    private String sourceReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "data_source_id")
    private DataSource dataSource;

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

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getSourceReference() {
        return sourceReference;
    }

    public void setSourceReference(String sourceReference) {
        this.sourceReference = sourceReference;
    }

    public DataSource getDataSource() {
        return dataSource;
    }

    public void setDataSource(DataSource dataSource) {
        this.dataSource = dataSource;
    }
}
