package com.startup.builder.service;

import com.startup.builder.dto.*;
import com.startup.builder.entity.*;
import com.startup.builder.exception.ResourceNotFoundException;
import com.startup.builder.mapper.StartupBuilderMapper;
import com.startup.builder.repository.*;
import com.startup.builder.messaging.StartupProjectEvent;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Instant;
import java.util.List;

/**
 * Business logic layer for the Startup Builder service.
 *
 * Rules:
 * - All public methods return DTOs (never raw JPA entities) to prevent
 *   lazy-loading serialization exceptions in the controller layer.
 * - Throws {@link ResourceNotFoundException} (Ã¢â€ â€™ HTTP 404) for missing resources.
 * - Write operations are {@code @Transactional}; reads use the class-level
 *   read-only transaction and are overridden individually as needed.
 */
@Service
@Transactional(readOnly = true)
public class StartupBuilderService {

    private final StartupProjectRepository projects;
    private final BusinessIdeaRepository ideas;
    private final BusinessPlanRepository plans;
    private final ProjectGoalRepository goals;
    private final ProjectTaskRepository tasks;
    private final ApplicationEventPublisher eventPublisher;

    public StartupBuilderService(StartupProjectRepository projects,
                                  BusinessIdeaRepository ideas,
                                  BusinessPlanRepository plans,
                                  ProjectGoalRepository goals,
                                  ProjectTaskRepository tasks,
                                  ApplicationEventPublisher eventPublisher) {
        this.projects = projects;
        this.ideas = ideas;
        this.plans = plans;
        this.goals = goals;
        this.tasks = tasks;
        this.eventPublisher = eventPublisher;
    }

    // Ã¢â€â‚¬Ã¢â€â‚¬ Helpers Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬

    private StartupProject requireProject(Long id) {
        return projects.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StartupProject", id));
    }

    private BusinessIdea requireIdea(Long id) {
        return ideas.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("BusinessIdea", id));
    }

    private BusinessPlan requirePlan(Long projectId) {
        return plans.findByProjectId(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "BusinessPlan for project with id " + projectId + " not found"));
    }

    private ProjectGoal requireGoal(Long id) {
        return goals.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ProjectGoal", id));
    }

    private ProjectTask requireTask(Long id) {
        return tasks.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ProjectTask", id));
    }

    // Ã¢â€â‚¬Ã¢â€â‚¬ Projects Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬

    @Cacheable(cacheNames = "projects", key = "'all'")
    public List<ProjectResponse> allProjects() {
        return projects.findAll().stream().map(StartupBuilderMapper::toResponse).toList();
    }

    @Cacheable(cacheNames = "project", key = "#id")
    public ProjectResponse project(Long id) {
        return StartupBuilderMapper.toResponse(requireProject(id));
    }

    @Transactional
    @CacheEvict(cacheNames = {"projects", "project"}, allEntries = true)
    public ProjectResponse createProject(CreateProjectRequest request) {
        StartupProject p = new StartupProject();
        p.setOwnerId(request.ownerId());
        p.setName(request.name());
        p.setDescription(request.description());
        p.setCategory(request.category());
        p.setStatus(request.status() == null || request.status().isBlank() ? "PLANNING" : request.status());
        p.setCreatedAt(request.createdAt() == null ? LocalDateTime.now() : request.createdAt());
        StartupProject saved = projects.save(p);
        publishProjectEvent(saved, "CREATED");
        return StartupBuilderMapper.toResponse(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = {"projects", "project"}, allEntries = true)
    public ProjectResponse updateProject(Long id, UpdateProjectRequest request) {
        StartupProject p = requireProject(id);
        if (request.ownerId() != null)    p.setOwnerId(request.ownerId());
        if (request.name() != null)       p.setName(request.name());
        if (request.description() != null) p.setDescription(request.description());
        if (request.category() != null)   p.setCategory(request.category());
        if (request.status() != null && !request.status().isBlank()) p.setStatus(request.status());
        if (request.createdAt() != null)  p.setCreatedAt(request.createdAt());
        StartupProject saved = projects.save(p);
        publishProjectEvent(saved, "UPDATED");
        return StartupBuilderMapper.toResponse(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = {"projects", "project"}, allEntries = true)
    public void deleteProject(Long id) {
        StartupProject project = requireProject(id);
        publishProjectEvent(project, "DELETED");
        projects.delete(project);
    }

    // Ã¢â€â‚¬Ã¢â€â‚¬ Business Ideas Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬

    private void publishProjectEvent(StartupProject project, String action) {
        eventPublisher.publishEvent(new StartupProjectEvent(project.getId(), project.getOwnerId(),
                project.getName(), action, Instant.now()));
    }

    public List<IdeaResponse> ideas(Long projectId) {
        requireProject(projectId); // validate parent exists
        return ideas.findByProjectId(projectId).stream().map(StartupBuilderMapper::toResponse).toList();
    }

    public IdeaResponse idea(Long id) {
        return StartupBuilderMapper.toResponse(requireIdea(id));
    }

    @Transactional
    public IdeaResponse addIdea(Long projectId, CreateIdeaRequest request) {
        BusinessIdea idea = new BusinessIdea();
        idea.setTitle(request.title());
        idea.setDescription(request.description());
        idea.setTargetMarket(request.targetMarket());
        idea.setProblemSolved(request.problemSolved());
        idea.setProject(requireProject(projectId));
        return StartupBuilderMapper.toResponse(ideas.save(idea));
    }

    @Transactional
    public IdeaResponse updateIdea(Long id, UpdateIdeaRequest request) {
        BusinessIdea idea = requireIdea(id);
        if (request.title() != null)         idea.setTitle(request.title());
        if (request.description() != null)   idea.setDescription(request.description());
        if (request.targetMarket() != null)  idea.setTargetMarket(request.targetMarket());
        if (request.problemSolved() != null) idea.setProblemSolved(request.problemSolved());
        return StartupBuilderMapper.toResponse(ideas.save(idea));
    }

    @Transactional
    public void deleteIdea(Long id) {
        ideas.delete(requireIdea(id));
    }

    // Ã¢â€â‚¬Ã¢â€â‚¬ Business Plan Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬

    public PlanResponse plan(Long projectId) {
        requireProject(projectId); // validate parent exists
        return StartupBuilderMapper.toResponse(requirePlan(projectId));
    }

    @Transactional
    public PlanResponse createPlan(Long projectId, CreatePlanRequest request) {
        StartupProject project = requireProject(projectId);
        // Upsert: replace any existing plan
        BusinessPlan plan = plans.findByProjectId(projectId).orElse(new BusinessPlan());
        plan.setObjectives(request.objectives());
        plan.setTargetAudience(request.targetAudience());
        plan.setRevenueModel(request.revenueModel());
        plan.setEstimatedBudget(request.estimatedBudget());
        plan.setProject(project);
        return StartupBuilderMapper.toResponse(plans.save(plan));
    }

    @Transactional
    public PlanResponse updatePlan(Long projectId, UpdatePlanRequest request) {
        requireProject(projectId);
        BusinessPlan plan = requirePlan(projectId);
        if (request.objectives() != null)     plan.setObjectives(request.objectives());
        if (request.targetAudience() != null) plan.setTargetAudience(request.targetAudience());
        if (request.revenueModel() != null)   plan.setRevenueModel(request.revenueModel());
        if (request.estimatedBudget() != null) plan.setEstimatedBudget(request.estimatedBudget());
        return StartupBuilderMapper.toResponse(plans.save(plan));
    }

    @Transactional
    public void deletePlan(Long projectId) {
        plans.delete(requirePlan(projectId));
    }

    // Ã¢â€â‚¬Ã¢â€â‚¬ Project Goals Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬

    public List<GoalResponse> goals(Long projectId) {
        requireProject(projectId);
        return goals.findByProjectId(projectId).stream().map(StartupBuilderMapper::toResponse).toList();
    }

    public GoalResponse goal(Long id) {
        return StartupBuilderMapper.toResponse(requireGoal(id));
    }

    @Transactional
    public GoalResponse createGoal(Long projectId, CreateGoalRequest request) {
        ProjectGoal goal = new ProjectGoal();
        goal.setTitle(request.title());
        goal.setDescription(request.description());
        goal.setDeadline(request.deadline());
        goal.setStatus(request.status() == null || request.status().isBlank() ? "TODO" : request.status());
        goal.setProject(requireProject(projectId));
        return StartupBuilderMapper.toResponse(goals.save(goal));
    }

    @Transactional
    public GoalResponse updateGoal(Long id, UpdateGoalRequest request) {
        ProjectGoal goal = requireGoal(id);
        if (request.title() != null)       goal.setTitle(request.title());
        if (request.description() != null) goal.setDescription(request.description());
        if (request.deadline() != null)    goal.setDeadline(request.deadline());
        if (request.status() != null && !request.status().isBlank()) goal.setStatus(request.status());
        return StartupBuilderMapper.toResponse(goals.save(goal));
    }

    @Transactional
    public GoalResponse completeGoal(Long id) {
        ProjectGoal goal = requireGoal(id);
        goal.setStatus("COMPLETED");
        return StartupBuilderMapper.toResponse(goals.save(goal));
    }

    @Transactional
    public void deleteGoal(Long id) {
        goals.delete(requireGoal(id));
    }

    // Ã¢â€â‚¬Ã¢â€â‚¬ Project Tasks Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬

    public List<TaskResponse> tasks(Long goalId) {
        requireGoal(goalId);
        return tasks.findByGoalId(goalId).stream().map(StartupBuilderMapper::toResponse).toList();
    }

    public TaskResponse task(Long id) {
        return StartupBuilderMapper.toResponse(requireTask(id));
    }

    @Transactional
    public TaskResponse createTask(Long goalId, CreateTaskRequest request) {
        ProjectTask task = new ProjectTask();
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        task.setStatus(request.status() == null || request.status().isBlank() ? "TODO" : request.status());
        task.setGoal(requireGoal(goalId));
        return StartupBuilderMapper.toResponse(tasks.save(task));
    }

    @Transactional
    public TaskResponse updateTask(Long id, UpdateTaskRequest request) {
        ProjectTask task = requireTask(id);
        if (request.title() != null)       task.setTitle(request.title());
        if (request.description() != null) task.setDescription(request.description());
        if (request.dueDate() != null)     task.setDueDate(request.dueDate());
        if (request.status() != null && !request.status().isBlank()) task.setStatus(request.status());
        return StartupBuilderMapper.toResponse(tasks.save(task));
    }

    @Transactional
    public TaskResponse completeTask(Long id) {
        ProjectTask task = requireTask(id);
        task.setStatus("COMPLETED");
        return StartupBuilderMapper.toResponse(tasks.save(task));
    }

    @Transactional
    public void deleteTask(Long id) {
        tasks.delete(requireTask(id));
    }
}
