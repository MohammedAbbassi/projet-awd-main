package com.startup.ai.repository;

import com.startup.ai.entity.AiRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AiRecommendationRepository extends JpaRepository<AiRecommendation, Long> {
    List<AiRecommendation> findByProjectIdOrderByImpactScoreDesc(Long projectId);
    List<AiRecommendation> findByAppliedFalseOrderByImpactScoreDesc();
}
