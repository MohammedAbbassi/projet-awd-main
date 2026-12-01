package com.esprit.awd.marketing.repository;

import com.esprit.awd.marketing.entity.OutboxEvent;
import com.esprit.awd.marketing.entity.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus status);

    boolean existsByEventIdAndStatus(String eventId, OutboxStatus status);
}
