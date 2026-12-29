package com.startup.builder.controller;

import com.startup.builder.dto.CreateProjectRequest;
import com.startup.builder.dto.GoalResponse;
import com.startup.builder.dto.IdeaResponse;
import com.startup.builder.dto.ProjectResponse;
import com.startup.builder.dto.TaskResponse;
import com.startup.builder.dto.UpdateProjectRequest;
import com.startup.builder.exception.ResourceNotFoundException;
import com.startup.builder.service.StartupBuilderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = StartupBuilderController.class)
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
class StartupBuilderControllerMockMvcTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StartupBuilderService service;

    private ProjectResponse sampleProject() {
        return new ProjectResponse(7L, 2, "EcoDelivery", "Green delivery platform",
                "GreenTech", "PLANNING", LocalDateTime.of(2026, 1, 2, 10, 0));
    }

    @Test
    void getProjectsReturnsList() throws Exception {
        when(service.allProjects()).thenReturn(List.of(sampleProject()));
        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].name").value("EcoDelivery"));
    }

    @Test
    void getProjectByIdReturnsProject() throws Exception {
        when(service.project(7L)).thenReturn(sampleProject());
        mockMvc.perform(get("/api/projects/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("EcoDelivery"));
    }

    @Test
    void postProjectCreatesProject() throws Exception {
        when(service.createProject(any(CreateProjectRequest.class))).thenReturn(sampleProject());
        mockMvc.perform(post("/api/projects").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerId":2,"name":"EcoDelivery","description":"Green delivery platform",
                                 "category":"GreenTech","status":"PLANNING"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/projects/7")))
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void putProjectUpdatesProject() throws Exception {
        when(service.updateProject(eq(7L), any(UpdateProjectRequest.class))).thenReturn(sampleProject());
        mockMvc.perform(put("/api/projects/7").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerId":2,"name":"EcoDelivery","description":"Green delivery platform",
                                 "category":"GreenTech","status":"ACTIVE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void deleteProjectReturnsNoContent() throws Exception {
        doNothing().when(service).deleteProject(7L);
        mockMvc.perform(delete("/api/projects/7")).andExpect(status().isNoContent());
        verify(service).deleteProject(7L);
    }

    @Test
    void missingProjectUsesRfc9457ProblemDetails() throws Exception {
        when(service.project(404L)).thenThrow(new ResourceNotFoundException("StartupProject", 404L));
        mockMvc.perform(get("/api/projects/404").accept("application/problem+json"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("StartupProject with id 404 not found"));
    }

    @Test
    void getIdeaByIdReturnsIdea() throws Exception {
        IdeaResponse idea = new IdeaResponse(11L, "EV Bike Fleet", "Last-mile delivery", "SMBs", "High fuel cost", 7L);
        when(service.idea(11L)).thenReturn(idea);
        mockMvc.perform(get("/api/ideas/11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.title").value("EV Bike Fleet"));
    }

    @Test
    void getGoalByIdReturnsGoal() throws Exception {
        GoalResponse goal = new GoalResponse(21L, "Launch MVP", "Beta release", null, "TODO", 7L);
        when(service.goal(21L)).thenReturn(goal);
        mockMvc.perform(get("/api/goals/21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.title").value("Launch MVP"));
    }

    @Test
    void getTaskByIdReturnsTask() throws Exception {
        TaskResponse task = new TaskResponse(31L, "Build landing page", "Next.js page", null, "IN_PROGRESS", 21L);
        when(service.task(31L)).thenReturn(task);
        mockMvc.perform(get("/api/tasks/31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(31))
                .andExpect(jsonPath("$.title").value("Build landing page"));
    }
}
