package com.startup.builder.repository;
import com.startup.builder.entity.ProjectGoal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ProjectGoalRepository extends JpaRepository<ProjectGoal, Long> {
    List<ProjectGoal> findByProjectId(Long projectId);
}