package com.startup.builder.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "business_ideas")
@Getter @Setter @NoArgsConstructor
public class BusinessIdea {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    @Column(length = 2000) private String description;
    private String targetMarket;
    @Column(length = 2000) private String problemSolved;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    @JsonBackReference("project-ideas")
    private StartupProject project;
}