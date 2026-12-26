package com.esprit.awd.orderinventory.repository;

import com.esprit.awd.orderinventory.model.OutboxEvent;
import com.esprit.awd.orderinventory.model.OutboxEventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop50ByStatusInAndRetryCountLessThanOrderByCreatedAtAsc(
            List<OutboxEventStatus> statuses,
            int maxRetries
    );

    Optional<OutboxEvent> findByEventId(String eventId);
}
