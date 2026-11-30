package com.startup.builder.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "startup_projects")
@Getter @Setter @NoArgsConstructor
public class StartupProject {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Integer ownerId;
    private String name;
    @Column(length = 2000) private String description;
    private String category;
    private String status = "PLANNING";
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("project-ideas")
    private List<BusinessIdea> businessIdeas = new ArrayList<>();

    @OneToOne(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("project-plan")
    private BusinessPlan businessPlan;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("project-goals")
    private List<ProjectGoal> goals = new ArrayList<>();
}