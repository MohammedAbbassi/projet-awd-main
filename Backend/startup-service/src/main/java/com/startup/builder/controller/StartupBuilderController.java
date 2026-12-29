package com.startup.builder.controller;

import com.startup.builder.dto.*;
import com.startup.builder.service.StartupBuilderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * REST controller for the Startup Builder domain.
 *
 * All endpoints accept and return DTOs — raw JPA entities never leave this layer.
 * This prevents lazy-loading serialization failures and circular-reference issues
 * caused by {@code @JsonBackReference} / {@code @JsonIgnore} on the entity side.
 */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('USER', 'SELLER', 'ADMIN')")
@Tag(name = "Startup Builder", description = "Manage startup projects, ideas, plans, goals, and tasks")
public class StartupBuilderController {

    private final StartupBuilderService service;

    public StartupBuilderController(StartupBuilderService service) {
        this.service = service;
    }

    // ── Projects ──────────────────────────────────────────────────────────────

    @GetMapping("/projects")
    @Operation(summary = "List all startup projects")
    @ApiResponse(responseCode = "200", description = "List of projects")
    public List<ProjectResponse> allProjects() {
        return service.allProjects();
    }

    @GetMapping("/projects/{id}")
    @Operation(summary = "Get a project by id")
    @ApiResponse(responseCode = "200", description = "Project found")
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProjectResponse project(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id) {
        return service.project(id);
    }

    @PostMapping("/projects")
    @Operation(summary = "Create a startup project")
    @ApiResponse(responseCode = "201", description = "Project created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ProjectResponse> createProject(
            @Valid @RequestBody CreateProjectRequest request) {
        ProjectResponse created = service.createProject(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/projects/{id}")
    @Operation(summary = "Update a startup project")
    @ApiResponse(responseCode = "200", description = "Project updated")
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ProjectResponse updateProject(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequest request) {
        return service.updateProject(id, request);
    }

    @DeleteMapping("/projects/{id}")
    @Operation(summary = "Delete a startup project (also deletes all child entities)")
    @ApiResponse(responseCode = "204", description = "Project deleted")
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> deleteProject(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id) {
        service.deleteProject(id);
        return ResponseEntity.noContent().build();
    }

    // ── Business Ideas ────────────────────────────────────────────────────────

    @GetMapping("/projects/{id}/ideas")
    @Operation(summary = "List all business ideas for a project")
    @ApiResponse(responseCode = "200", description = "List of ideas")
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<IdeaResponse> ideas(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id) {
        return service.ideas(id);
    }

    @GetMapping("/ideas/{id}")
    @Operation(summary = "Get a business idea by id")
    @ApiResponse(responseCode = "200", description = "Idea found")
    @ApiResponse(responseCode = "404", description = "Idea not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public IdeaResponse idea(
            @Parameter(description = "Idea id", example = "1") @PathVariable Long id) {
        return service.idea(id);
    }

    @PostMapping("/projects/{id}/ideas")
    @Operation(summary = "Add a business idea to a project")
    @ApiResponse(responseCode = "201", description = "Idea created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<IdeaResponse> createIdea(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id,
            @Valid @RequestBody CreateIdeaRequest request) {
        IdeaResponse created = service.addIdea(id, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/ideas/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/ideas/{id}")
    @Operation(summary = "Update a business idea")
    @ApiResponse(responseCode = "200", description = "Idea updated")
    @ApiResponse(responseCode = "404", description = "Idea not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public IdeaResponse updateIdea(
            @Parameter(description = "Idea id", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdateIdeaRequest request) {
        return service.updateIdea(id, request);
    }

    @DeleteMapping("/ideas/{id}")
    @Operation(summary = "Delete a business idea")
    @ApiResponse(responseCode = "204", description = "Idea deleted")
    @ApiResponse(responseCode = "404", description = "Idea not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> deleteIdea(
            @Parameter(description = "Idea id", example = "1") @PathVariable Long id) {
        service.deleteIdea(id);
        return ResponseEntity.noContent().build();
    }

    // ── Business Plan ─────────────────────────────────────────────────────────

    @GetMapping("/projects/{id}/plan")
    @Operation(summary = "Get the business plan for a project")
    @ApiResponse(responseCode = "200", description = "Business plan found")
    @ApiResponse(responseCode = "404", description = "Project or plan not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public PlanResponse plan(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id) {
        return service.plan(id);
    }

    @PostMapping("/projects/{id}/plan")
    @Operation(summary = "Create (or replace) the business plan for a project",
            description = "If a plan already exists for this project it will be replaced.")
    @ApiResponse(responseCode = "201", description = "Plan created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<PlanResponse> createPlan(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id,
            @Valid @RequestBody CreatePlanRequest request) {
        PlanResponse created = service.createPlan(id, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/projects/{id}/plan")
    @Operation(summary = "Update the business plan for a project")
    @ApiResponse(responseCode = "200", description = "Plan updated")
    @ApiResponse(responseCode = "404", description = "Project or plan not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public PlanResponse updatePlan(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdatePlanRequest request) {
        return service.updatePlan(id, request);
    }

    @DeleteMapping("/projects/{id}/plan")
    @Operation(summary = "Delete the business plan for a project")
    @ApiResponse(responseCode = "204", description = "Plan deleted")
    @ApiResponse(responseCode = "404", description = "Project or plan not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> deletePlan(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id) {
        service.deletePlan(id);
        return ResponseEntity.noContent().build();
    }

    // ── Project Goals ─────────────────────────────────────────────────────────

    @GetMapping("/projects/{id}/goals")
    @Operation(summary = "List all goals for a project")
    @ApiResponse(responseCode = "200", description = "List of goals")
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<GoalResponse> goals(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id) {
        return service.goals(id);
    }

    @GetMapping("/goals/{id}")
    @Operation(summary = "Get a project goal by id")
    @ApiResponse(responseCode = "200", description = "Goal found")
    @ApiResponse(responseCode = "404", description = "Goal not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public GoalResponse goal(
            @Parameter(description = "Goal id", example = "1") @PathVariable Long id) {
        return service.goal(id);
    }

    @PostMapping("/projects/{id}/goals")
    @Operation(summary = "Add a goal to a project")
    @ApiResponse(responseCode = "201", description = "Goal created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<GoalResponse> createGoal(
            @Parameter(description = "Project id", example = "1") @PathVariable Long id,
            @Valid @RequestBody CreateGoalRequest request) {
        GoalResponse created = service.createGoal(id, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/goals/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/goals/{id}")
    @Operation(summary = "Update a project goal")
    @ApiResponse(responseCode = "200", description = "Goal updated")
    @ApiResponse(responseCode = "404", description = "Goal not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public GoalResponse updateGoal(
            @Parameter(description = "Goal id", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdateGoalRequest request) {
        return service.updateGoal(id, request);
    }

    @PatchMapping("/goals/{id}/complete")
    @Operation(summary = "Mark a goal as COMPLETED")
    @ApiResponse(responseCode = "200", description = "Goal marked as completed")
    @ApiResponse(responseCode = "404", description = "Goal not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public GoalResponse completeGoal(
            @Parameter(description = "Goal id", example = "1") @PathVariable Long id) {
        return service.completeGoal(id);
    }

    @DeleteMapping("/goals/{id}")
    @Operation(summary = "Delete a goal (also deletes its tasks)")
    @ApiResponse(responseCode = "204", description = "Goal deleted")
    @ApiResponse(responseCode = "404", description = "Goal not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> deleteGoal(
            @Parameter(description = "Goal id", example = "1") @PathVariable Long id) {
        service.deleteGoal(id);
        return ResponseEntity.noContent().build();
    }

    // ── Project Tasks ─────────────────────────────────────────────────────────

    @GetMapping("/goals/{id}/tasks")
    @Operation(summary = "List all tasks for a goal")
    @ApiResponse(responseCode = "200", description = "List of tasks")
    @ApiResponse(responseCode = "404", description = "Goal not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<TaskResponse> tasks(
            @Parameter(description = "Goal id", example = "1") @PathVariable Long id) {
        return service.tasks(id);
    }

    @GetMapping("/tasks/{id}")
    @Operation(summary = "Get a project task by id")
    @ApiResponse(responseCode = "200", description = "Task found")
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TaskResponse task(
            @Parameter(description = "Task id", example = "1") @PathVariable Long id) {
        return service.task(id);
    }

    @PostMapping("/goals/{id}/tasks")
    @Operation(summary = "Add a task to a goal")
    @ApiResponse(responseCode = "201", description = "Task created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Goal not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<TaskResponse> createTask(
            @Parameter(description = "Goal id", example = "1") @PathVariable Long id,
            @Valid @RequestBody CreateTaskRequest request) {
        TaskResponse created = service.createTask(id, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/tasks/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/tasks/{id}")
    @Operation(summary = "Update a project task")
    @ApiResponse(responseCode = "200", description = "Task updated")
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TaskResponse updateTask(
            @Parameter(description = "Task id", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request) {
        return service.updateTask(id, request);
    }

    @PatchMapping("/tasks/{id}/complete")
    @Operation(summary = "Mark a task as COMPLETED")
    @ApiResponse(responseCode = "200", description = "Task marked as completed")
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TaskResponse completeTask(
            @Parameter(description = "Task id", example = "1") @PathVariable Long id) {
        return service.completeTask(id);
    }

    @DeleteMapping("/tasks/{id}")
    @Operation(summary = "Delete a task")
    @ApiResponse(responseCode = "204", description = "Task deleted")
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> deleteTask(
            @Parameter(description = "Task id", example = "1") @PathVariable Long id) {
        service.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}
