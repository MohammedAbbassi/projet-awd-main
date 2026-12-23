package com.esprit.awd.marketing.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entite UML MarketingCampaign : represente une campagne marketing d'une boutique/vendeur.
 */
@Entity
@Table(name = "campaigns")
public class MarketingCampaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long storeId;

    @Column(nullable = false)
    private String ownerEmail;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String channel = "OMNICHANNEL";

    @Column(length = 1000)
    private String objective;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal budget = BigDecimal.ZERO;

    private LocalDate startDate;

    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CampaignStatus status = CampaignStatus.DRAFT;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @JsonIgnore
    @BatchSize(size = 25)
    @OneToMany(mappedBy = "campaign", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MarketingContent> contents = new ArrayList<>();

    @JsonIgnore
    @BatchSize(size = 25)
    @OneToMany(mappedBy = "campaign")
    private List<ScheduledPublication> scheduledPublications = new ArrayList<>();

    public MarketingCampaign() {}

    public void createCampaign(Long storeId,
                               String ownerEmail,
                               String name,
                               String channel,
                               String objective,
                               BigDecimal budget,
                               LocalDate startDate,
                               LocalDate endDate,
                               CampaignStatus status) {
        this.storeId = storeId;
        this.ownerEmail = ownerEmail;
        updateCampaign(name, channel, objective, budget, startDate, endDate, status);
        if (this.status == null) {
            this.status = CampaignStatus.DRAFT;
        }
    }

    public void updateCampaign(String name,
                               String channel,
                               String objective,
                               BigDecimal budget,
                               LocalDate startDate,
                               LocalDate endDate,
                               CampaignStatus status) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
        if (channel != null && !channel.isBlank()) {
            this.channel = channel.trim().toUpperCase();
        }
        if (objective != null) {
            this.objective = objective.trim();
        }
        if (budget != null) {
            this.budget = budget;
        }
        this.startDate = startDate;
        this.endDate = endDate;
        if (status != null) {
            this.status = status;
        }
    }

    public void deleteCampaign() {
        this.status = CampaignStatus.CANCELLED;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = CampaignStatus.DRAFT;
        }
        if (this.budget == null) {
            this.budget = BigDecimal.ZERO;
        }
        if (this.channel == null || this.channel.isBlank()) {
            this.channel = "OMNICHANNEL";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public void setStoreId(Long storeId) { this.storeId = storeId; }
    public String getOwnerEmail() { return ownerEmail; }
    public void setOwnerEmail(String ownerEmail) { this.ownerEmail = ownerEmail; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getObjective() { return objective; }
    public void setObjective(String objective) { this.objective = objective; }
    public BigDecimal getBudget() { return budget; }
    public void setBudget(BigDecimal budget) { this.budget = budget; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public List<MarketingContent> getContents() { return contents; }
    public List<ScheduledPublication> getScheduledPublications() { return scheduledPublications; }
}
