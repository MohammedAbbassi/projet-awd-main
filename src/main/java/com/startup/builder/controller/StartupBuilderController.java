package com.startup.builder.controller;

import com.startup.builder.entity.*;
import com.startup.builder.service.StartupBuilderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class StartupBuilderController {
    private final StartupBuilderService service;

    public StartupBuilderController(StartupBuilderService service) {
        this.service = service;
    }

    @GetMapping("/projects")
    public List<StartupProject> allProjects() { return service.allProjects(); }

    @GetMapping("/projects/{id}")
    public StartupProject project(@PathVariable Long id) { return service.project(id); }

    @PostMapping("/projects")
    @ResponseStatus(HttpStatus.CREATED)
    public StartupProject createProject(@Valid @RequestBody StartupProject project) {
        return service.saveProject(project);
    }

    @PutMapping("/projects/{id}")
    public StartupProject updateProject(@PathVariable Long id, @Valid @RequestBody StartupProject project) {
        project.setId(id);
        return service.saveProject(project);
    }

    @DeleteMapping("/projects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(@PathVariable Long id) { service.deleteProject(id); }

    @GetMapping("/projects/{id}/ideas")
    public List<BusinessIdea> ideas(@PathVariable Long id) { return service.ideas(id); }

    @PostMapping("/projects/{id}/ideas")
    @ResponseStatus(HttpStatus.CREATED)
    public BusinessIdea createIdea(@PathVariable Long id, @Valid @RequestBody BusinessIdea idea) {
        return service.addIdea(id, idea);
    }

    @PutMapping("/ideas/{id}")
    public BusinessIdea updateIdea(@PathVariable Long id, @Valid @RequestBody BusinessIdea idea) {
        return service.updateIdea(id, idea);
    }

    @DeleteMapping("/ideas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteIdea(@PathVariable Long id) { service.deleteIdea(id); }

    @GetMapping("/projects/{id}/plan")
    public BusinessPlan plan(@PathVariable Long id) { return service.plan(id); }

    @PostMapping("/projects/{id}/plan")
    @ResponseStatus(HttpStatus.CREATED)
    public BusinessPlan createPlan(@PathVariable Long id, @Valid @RequestBody BusinessPlan plan) {
        return service.savePlan(id, plan);
    }

    @PutMapping("/projects/{id}/plan")
    public BusinessPlan updatePlan(@PathVariable Long id, @Valid @RequestBody BusinessPlan plan) {
        return service.savePlan(id, plan);
    }

    @DeleteMapping("/projects/{id}/plan")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlan(@PathVariable Long id) { service.deletePlan(id); }

    @GetMapping("/projects/{id}/goals")
    public List<ProjectGoal> goals(@PathVariable Long id) { return service.goals(id); }

    @PostMapping("/projects/{id}/goals")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectGoal createGoal(@PathVariable Long id, @Valid @RequestBody ProjectGoal goal) {
        return service.addGoal(id, goal);
    }

    @PutMapping("/goals/{id}")
    public ProjectGoal updateGoal(@PathVariable Long id, @Valid @RequestBody ProjectGoal goal) {
        return service.updateGoal(id, goal);
    }

    @PatchMapping("/goals/{id}/complete")
    public ProjectGoal completeGoal(@PathVariable Long id) { return service.completeGoal(id); }

    @DeleteMapping("/goals/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGoal(@PathVariable Long id) { service.deleteGoal(id); }

    @GetMapping("/goals/{id}/tasks")
    public List<ProjectTask> tasks(@PathVariable Long id) { return service.tasks(id); }

    @PostMapping("/goals/{id}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectTask createTask(@PathVariable Long id, @Valid @RequestBody ProjectTask task) {
        return service.addTask(id, task);
    }

    @PutMapping("/tasks/{id}")
    public ProjectTask updateTask(@PathVariable Long id, @Valid @RequestBody ProjectTask task) {
        return service.updateTask(id, task);
    }

    @PatchMapping("/tasks/{id}/complete")
    public ProjectTask completeTask(@PathVariable Long id) { return service.completeTask(id); }

    @DeleteMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long id) { service.deleteTask(id); }
}
