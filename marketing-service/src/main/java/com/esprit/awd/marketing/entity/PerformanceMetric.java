package com.esprit.awd.marketing.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Entite UML PerformanceMetric : suivi des indicateurs de performance d'une publication.
 * Formule d'engagement : (likes + comments + shares) / reach * 100 (arrondi a 2 decimales, 0.0 si reach == 0).
 */
@Entity
@Table(name = "performance_metrics")
public class PerformanceMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer reach = 0;

    @Column(nullable = false)
    private Integer likes = 0;

    @Column(nullable = false)
    private Integer comments = 0;

    @Column(nullable = false)
    private Integer shares = 0;

    @Column(nullable = false)
    private Double engagementRate = 0.0;

    @Column(nullable = false)
    private String dataSource = "MANUAL_ENTRY";

    @Column(nullable = false, updatable = false)
    private LocalDateTime recordedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "publication_id", nullable = false)
    private ScheduledPublication publication;

    public PerformanceMetric() {}

    public double calculateEngagement() {
        if (reach == null || reach <= 0) {
            this.engagementRate = 0.0;
            return 0.0;
        }
        long totalInteractions = (likes != null ? likes.longValue() : 0L)
                + (comments != null ? comments.longValue() : 0L)
                + (shares != null ? shares.longValue() : 0L);
        double rate = (totalInteractions * 100.0) / reach;
        this.engagementRate = BigDecimal.valueOf(rate).setScale(2, RoundingMode.HALF_UP).doubleValue();
        return this.engagementRate;
    }

    public void updateMetric(int reach, int likes, int comments, int shares) {
        if (reach < 0 || likes < 0 || comments < 0 || shares < 0) {
            throw new IllegalArgumentException("Les metriques (reach, likes, comments, shares) ne peuvent pas etre negatives");
        }
        this.reach = reach;
        this.likes = likes;
        this.comments = comments;
        this.shares = shares;
        calculateEngagement();
    }

    public void updateMetrics(int reach, int likes, int comments, int shares) {
        updateMetric(reach, likes, comments, shares);
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.recordedAt = now;
        this.updatedAt = now;
        if (this.dataSource == null || this.dataSource.isBlank()) {
            this.dataSource = "MANUAL_ENTRY";
        }
        calculateEngagement();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        calculateEngagement();
    }

    public Long getId() { return id; }
    public Integer getReach() { return reach; }
    public void setReach(Integer reach) { this.reach = reach; }
    public Integer getLikes() { return likes; }
    public void setLikes(Integer likes) { this.likes = likes; }
    public Integer getComments() { return comments; }
    public void setComments(Integer comments) { this.comments = comments; }
    public Integer getShares() { return shares; }
    public void setShares(Integer shares) { this.shares = shares; }
    public Double getEngagementRate() { return engagementRate; }
    public void setEngagementRate(Double engagementRate) { this.engagementRate = engagementRate; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public ScheduledPublication getPublication() { return publication; }
    public void setPublication(ScheduledPublication publication) { this.publication = publication; }
}
