package com.startup.ai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_recommendations")
public class AiRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long projectId;

    @Column(nullable = false)
    private String category; // BRANDING, MARKETING, PRICING, INVENTORY, STRATEGY

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String recommendationText;

    private Integer impactScore = 8; // 1-10

    private String actionableLink;

    private boolean applied = false;

    private LocalDateTime createdAt = LocalDateTime.now();

    public AiRecommendation() {}

    public AiRecommendation(Long projectId, String category, String title, String recommendationText, Integer impactScore, String actionableLink) {
        this.projectId = projectId;
        this.category = category;
        this.title = title;
        this.recommendationText = recommendationText;
        this.impactScore = impactScore;
        this.actionableLink = actionableLink;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getRecommendationText() { return recommendationText; }
    public void setRecommendationText(String recommendationText) { this.recommendationText = recommendationText; }

    public Integer getImpactScore() { return impactScore; }
    public void setImpactScore(Integer impactScore) { this.impactScore = impactScore; }

    public String getActionableLink() { return actionableLink; }
    public void setActionableLink(String actionableLink) { this.actionableLink = actionableLink; }

    public boolean isApplied() { return applied; }
    public void setApplied(boolean applied) { this.applied = applied; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
