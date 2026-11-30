package com.startup.builder.service;

import com.startup.builder.entity.*;
import com.startup.builder.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class StartupBuilderService {
    private final StartupProjectRepository projects;
    private final BusinessIdeaRepository ideas;
    private final BusinessPlanRepository plans;
    private final ProjectGoalRepository goals;
    private final ProjectTaskRepository tasks;

    public StartupBuilderService(StartupProjectRepository projects, BusinessIdeaRepository ideas,
            BusinessPlanRepository plans, ProjectGoalRepository goals, ProjectTaskRepository tasks) {
        this.projects = projects;
        this.ideas = ideas;
        this.plans = plans;
        this.goals = goals;
        this.tasks = tasks;
    }

    public List<StartupProject> allProjects() { return projects.findAll(); }

    public StartupProject project(Long id) {
        return projects.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Project not found: " + id));
    }

    public StartupProject saveProject(StartupProject p) { return projects.save(p); }
    public void deleteProject(Long id) {
        StartupProject project = project(id);
        projects.delete(project);
    }

    public List<BusinessIdea> ideas(Long projectId) { return ideas.findByProjectId(projectId); }

    public BusinessIdea addIdea(Long projectId, BusinessIdea idea) {
        idea.setProject(project(projectId));
        return ideas.save(idea);
    }

    public BusinessIdea updateIdea(Long id, BusinessIdea input) {
        BusinessIdea idea = ideas.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Business idea not found: " + id));
        idea.setTitle(input.getTitle());
        idea.setDescription(input.getDescription());
        idea.setTargetMarket(input.getTargetMarket());
        idea.setProblemSolved(input.getProblemSolved());
        return ideas.save(idea);
    }

    public void deleteIdea(Long id) {
        BusinessIdea idea = ideas.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Business idea not found: " + id));
        ideas.delete(idea);
    }

    public BusinessPlan plan(Long projectId) {
        return plans.findByProjectId(projectId).orElseThrow(() ->
                new IllegalArgumentException("Business plan not found for project: " + projectId));
    }

    public BusinessPlan savePlan(Long projectId, BusinessPlan input) {
        StartupProject p = project(projectId);
        plans.findByProjectId(projectId).ifPresent(old -> input.setId(old.getId()));
        input.setProject(p);
        return plans.save(input);
    }

    public void deletePlan(Long projectId) {
        BusinessPlan plan = plan(projectId);
        plans.delete(plan);
    }

    public List<ProjectGoal> goals(Long projectId) { return goals.findByProjectId(projectId); }

    public ProjectGoal addGoal(Long projectId, ProjectGoal goal) {
        goal.setProject(project(projectId));
        return goals.save(goal);
    }

    public ProjectGoal updateGoal(Long id, ProjectGoal input) {
        ProjectGoal goal = goals.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Project goal not found: " + id));
        goal.setTitle(input.getTitle());
        goal.setDescription(input.getDescription());
        goal.setDeadline(input.getDeadline());
        if (input.getStatus() != null) goal.setStatus(input.getStatus());
        return goals.save(goal);
    }

    public ProjectGoal completeGoal(Long id) {
        ProjectGoal goal = goals.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Project goal not found: " + id));
        goal.setStatus("COMPLETED");
        return goals.save(goal);
    }

    public void deleteGoal(Long id) {
        ProjectGoal goal = goals.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Project goal not found: " + id));
        goals.delete(goal);
    }

    public List<ProjectTask> tasks(Long goalId) { return tasks.findByGoalId(goalId); }

    public ProjectTask addTask(Long goalId, ProjectTask task) {
        ProjectGoal goal = goals.findById(goalId).orElseThrow(() ->
                new IllegalArgumentException("Project goal not found: " + goalId));
        task.setGoal(goal);
        return tasks.save(task);
    }

    public ProjectTask updateTask(Long id, ProjectTask input) {
        ProjectTask task = tasks.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Project task not found: " + id));
        task.setTitle(input.getTitle());
        task.setDescription(input.getDescription());
        task.setDueDate(input.getDueDate());
        if (input.getStatus() != null) task.setStatus(input.getStatus());
        return tasks.save(task);
    }

    public ProjectTask completeTask(Long id) {
        ProjectTask task = tasks.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Project task not found: " + id));
        task.setStatus("COMPLETED");
        return tasks.save(task);
    }

    public void deleteTask(Long id) {
        ProjectTask task = tasks.findById(id).orElseThrow(() ->
                new IllegalArgumentException("Project task not found: " + id));
        tasks.delete(task);
    }
}
