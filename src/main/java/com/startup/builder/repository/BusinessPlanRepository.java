package com.startup.builder.repository;
import com.startup.builder.entity.BusinessPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface BusinessPlanRepository extends JpaRepository<BusinessPlan, Long> {
    Optional<BusinessPlan> findByProjectId(Long projectId);
}