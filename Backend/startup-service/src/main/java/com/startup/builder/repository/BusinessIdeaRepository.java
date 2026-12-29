package com.startup.builder.repository;
import com.startup.builder.entity.BusinessIdea;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface BusinessIdeaRepository extends JpaRepository<BusinessIdea, Long> {
    List<BusinessIdea> findByProjectId(Long projectId);
}