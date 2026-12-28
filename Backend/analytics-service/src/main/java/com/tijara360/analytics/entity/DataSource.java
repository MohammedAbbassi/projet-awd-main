package com.tijara360.analytics.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * External or internal service origin providing analytics data.
 * One data source owns many {@link AnalyticsData} records.
 */
@Entity
@Table(name = "data_sources", indexes = {
        @Index(name = "idx_data_source_service_project", columnList = "service_name, project_id")
})
public class DataSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "service_name", nullable = false)
    private String serviceName;

    @Column(name = "source_type", nullable = false)
    private String sourceType;

    @Column(name = "last_sync_date")
    private LocalDateTime lastSyncDate;

    /** Scalar cross-service reference to startup_db.StartupProject.id (no FK). */
    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "dataSource")
    private List<AnalyticsData> analyticsData = new ArrayList<>();

    public DataSource() {
    }

    public DataSource(String serviceName, String sourceType) {
        this.serviceName = serviceName;
        this.sourceType = sourceType;
    }

    public DataSource(String serviceName, String sourceType, Long projectId) {
        this.serviceName = serviceName;
        this.sourceType = sourceType;
        this.projectId = projectId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public LocalDateTime getLastSyncDate() {
        return lastSyncDate;
    }

    public void setLastSyncDate(LocalDateTime lastSyncDate) {
        this.lastSyncDate = lastSyncDate;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<AnalyticsData> getAnalyticsData() {
        return analyticsData;
    }

    public void setAnalyticsData(List<AnalyticsData> analyticsData) {
        this.analyticsData = analyticsData;
    }
}
