package com.esprit.awd.marketing.event;

import com.esprit.awd.marketing.entity.OutboxEvent;
import com.esprit.awd.marketing.entity.OutboxStatus;
import com.esprit.awd.marketing.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Gere les transitions atomiques PENDING -> PROCESSING -> SENT/FAILED dans des transactions REQUIRES_NEW
 * afin que les appels reseau RabbitMQ s'executent hors transaction DB tout en assurant un verrouillage inter-instances.
 */
@Component
public class OutboxDispatchExecutor {

    private static final Logger log = LoggerFactory.getLogger(OutboxDispatchExecutor.class);

    private final OutboxEventRepository outboxRepository;

    @Value("${marketing.outbox.max-attempts:10}")
    private int maxOutboxAttempts;

    @Value("${marketing.outbox.base-backoff-seconds:5}")
    private long baseBackoffSeconds;

    @Value("${marketing.outbox.max-backoff-seconds:300}")
    private long maxBackoffSeconds;

    public OutboxDispatchExecutor(OutboxEventRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OutboxEvent claimForProcessing(Long outboxId) {
        LocalDateTime now = LocalDateTime.now();
        int updated = outboxRepository.claimForProcessing(
                outboxId,
                OutboxStatus.PENDING,
                OutboxStatus.PROCESSING,
                now
        );
        if (updated == 0) {
            return null;
        }
        return outboxRepository.findById(outboxId).orElse(null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSent(Long outboxId) {
        outboxRepository.findById(outboxId).ifPresent(outbox -> {
            outbox.setStatus(OutboxStatus.SENT);
            outbox.setSentAt(LocalDateTime.now());
            outbox.setLockedAt(null);
            outbox.setNextAttemptAt(null);
            outbox.setLastError(null);
            outboxRepository.save(outbox);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Long outboxId, String errorMessage, boolean permanent) {
        outboxRepository.findById(outboxId).ifPresent(outbox -> {
            int nextAttempt = (outbox.getAttemptCount() != null ? outbox.getAttemptCount() : 0) + 1;
            outbox.setAttemptCount(nextAttempt);
            outbox.setLockedAt(null);
            outbox.setLastError(truncateError(errorMessage));

            if (permanent || nextAttempt >= maxOutboxAttempts) {
                outbox.setStatus(OutboxStatus.FAILED);
                outbox.setNextAttemptAt(null);
                log.error("Evenement outbox {} passe en FAILED apres {} tentative(s) : {}",
                        outbox.getEventId(), nextAttempt, errorMessage);
            } else {
                long shift = Math.min(10, Math.max(0, nextAttempt - 1));
                long delaySeconds = Math.min(maxBackoffSeconds, Math.max(1L, baseBackoffSeconds) * (1L << shift));
                outbox.setStatus(OutboxStatus.PENDING);
                outbox.setNextAttemptAt(LocalDateTime.now().plusSeconds(delaySeconds));
                log.warn("RabbitMQ indisponible ou non confirme (evenement {} remis en outbox PENDING, tentative={}/{}, backoff={}s) : {}",
                        outbox.getEventId(), nextAttempt, maxOutboxAttempts, delaySeconds, errorMessage);
            }
            outboxRepository.save(outbox);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recoverStaleProcessing(LocalDateTime staleBefore) {
        return outboxRepository.recoverStaleProcessing(
                OutboxStatus.PROCESSING,
                OutboxStatus.PENDING,
                staleBefore,
                LocalDateTime.now(),
                "Recuperation outbox apres expiration du verrou PROCESSING"
        );
    }

    private String truncateError(String msg) {
        if (msg == null) {
            return null;
        }
        return msg.length() > 500 ? msg.substring(0, 500) : msg;
    }
}
