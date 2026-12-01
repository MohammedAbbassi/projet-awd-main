package com.startup.builder.mapper;

import com.startup.builder.dto.*;
import com.startup.builder.entity.*;

/**
 * Converts between JPA entities and DTOs.
 * Entities are never returned from controllers — only DTOs are.
 * This prevents lazy-loading serialization failures and circular references.
 */
public final class StartupBuilderMapper {

    private StartupBuilderMapper() {}

    // ── Project ───────────────────────────────────────────────────────────────

    public static ProjectResponse toResponse(StartupProject p) {
        return new ProjectResponse(
                p.getId(), p.getOwnerId(), p.getName(), p.getDescription(),
                p.getCategory(), p.getStatus(), p.getCreatedAt());
    }

    // ── BusinessIdea ──────────────────────────────────────────────────────────

    public static IdeaResponse toResponse(BusinessIdea i) {
        Long projectId = i.getProject() != null ? i.getProject().getId() : null;
        return new IdeaResponse(
                i.getId(), i.getTitle(), i.getDescription(),
                i.getTargetMarket(), i.getProblemSolved(), projectId);
    }

    // ── BusinessPlan ──────────────────────────────────────────────────────────

    public static PlanResponse toResponse(BusinessPlan p) {
        Long projectId = p.getProject() != null ? p.getProject().getId() : null;
        return new PlanResponse(
                p.getId(), p.getObjectives(), p.getTargetAudience(),
                p.getRevenueModel(), p.getEstimatedBudget(), projectId);
    }

    // ── ProjectGoal ───────────────────────────────────────────────────────────

    public static GoalResponse toResponse(ProjectGoal g) {
        Long projectId = g.getProject() != null ? g.getProject().getId() : null;
        return new GoalResponse(
                g.getId(), g.getTitle(), g.getDescription(),
                g.getDeadline(), g.getStatus(), projectId);
    }

    // ── ProjectTask ───────────────────────────────────────────────────────────

    public static TaskResponse toResponse(ProjectTask t) {
        Long goalId = t.getGoal() != null ? t.getGoal().getId() : null;
        return new TaskResponse(
                t.getId(), t.getTitle(), t.getDescription(),
                t.getDueDate(), t.getStatus(), goalId);
    }
}
