package com.startup.builder.repository;
import com.startup.builder.entity.ProjectTask;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ProjectTaskRepository extends JpaRepository<ProjectTask, Long> {
    List<ProjectTask> findByGoalId(Long goalId);
}