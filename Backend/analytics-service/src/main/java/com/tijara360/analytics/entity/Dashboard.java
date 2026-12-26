package com.tijara360.analytics.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Aggregation view for a merchant store or entrepreneurial project.
 * One dashboard owns many {@link AnalyticsReport} entities.
 */
@Entity
@Table(name = "dashboards")
public class Dashboard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "dashboard", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AnalyticsReport> reports = new ArrayList<>();

    public Dashboard() {
    }

    public Dashboard(String name, Long storeId) {
        this.name = name;
        this.storeId = storeId;
    }

    public void addReport(AnalyticsReport report) {
        reports.add(report);
        report.setDashboard(this);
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

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<AnalyticsReport> getReports() {
        return reports;
    }

    public void setReports(List<AnalyticsReport> reports) {
        this.reports = reports;
    }
}
