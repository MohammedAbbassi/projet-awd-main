package com.tijara360.analytics.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tijara360.analytics.config.RabbitConfig;
import com.tijara360.analytics.service.EventIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Consumes {@code ProjectCreated} events published by the Startup Builder
 * Service on queue {@code analytics.project.created.queue} and records project
 * metrics into {@code analytics_data} (SOP-104, SOP-106 Step 3).
 */
@Component
public class ProjectCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(ProjectCreatedListener.class);

    private final EventIngestionService ingestionService;
    private final ObjectMapper objectMapper;

    public ProjectCreatedListener(EventIngestionService ingestionService, ObjectMapper objectMapper) {
        this.ingestionService = ingestionService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_PROJECT_CREATED)
    public void onProjectCreated(Message message) {
        try {
            JsonNode root = EventSupport.parse(message, objectMapper);
            JsonNode payload = EventSupport.payload(root, objectMapper);

            long projectId = EventSupport.longOr(payload, 0L,
                    "projectId", "project_id", "id");
            Long ownerId = EventSupport.nullableLong(payload,
                    "ownerId", "owner_id", "userId", "user_id");
            String projectName = EventSupport.textOr(payload, null,
                    "projectName", "project_name", "name", "title");
            LocalDateTime occurredAt = EventSupport.occurredAt(payload, root);

            log.info("Consuming ProjectCreated: projectId={}, ownerId={}, projectName={}",
                    projectId, ownerId, projectName);
            ingestionService.ingestProjectCreated(projectId, ownerId, projectName, occurredAt);
        } catch (Exception e) {
            log.warn("Dropping unparseable ProjectCreated payload: {} ({})",
                    rawBody(message), e.getMessage());
        }
    }

    private String rawBody(Message message) {
        return new String(message.getBody(), StandardCharsets.UTF_8);
    }
}
