package com.startup.builder.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "business_plans")
@Getter @Setter @NoArgsConstructor
public class BusinessPlan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(length = 3000) private String objectives;
    private String targetAudience;
    private String revenueModel;
    private Double estimatedBudget;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", unique = true, nullable = false)
    @JsonBackReference("project-plan")
    private StartupProject project;
}