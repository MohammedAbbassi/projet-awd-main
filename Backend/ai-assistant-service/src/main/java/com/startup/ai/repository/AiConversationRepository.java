package com.startup.ai.repository;

import com.startup.ai.entity.AiConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AiConversationRepository extends JpaRepository<AiConversation, Long> {
    List<AiConversation> findByProjectId(Long projectId);
    List<AiConversation> findByUserEmailOrderByUpdatedAtDesc(String userEmail);
}
