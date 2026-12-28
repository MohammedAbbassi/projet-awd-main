package com.tijara360.analytics.service;

import com.tijara360.analytics.client.StartupClient;
import com.tijara360.analytics.repository.AnalyticsDataRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Live project metrics obtained from the Startup Builder Service over OpenFeign.
 * Falls back to the locally ingested {@code PROJECT_CREATED} events whenever the
 * peer service is unreachable, preserving bounded-context autonomy.
 */
@Service
public class ProjectMetricsService {

    private static final Logger log = LoggerFactory.getLogger(ProjectMetricsService.class);

    private final StartupClient startupClient;
    private final AnalyticsDataRepository dataRepository;

    public ProjectMetricsService(StartupClient startupClient, AnalyticsDataRepository dataRepository) {
        this.startupClient = startupClient;
        this.dataRepository = dataRepository;
    }

    /** Returns the real-time project count from startup-service, if reachable. */
    public Optional<Integer> fetchLiveProjectCount() {
        try {
            List<Map<String, Object>> projects = startupClient.listProjects();
            if (projects != null) {
                return Optional.of(projects.size());
            }
        } catch (Exception e) {
            log.warn("startup-service unavailable over OpenFeign ({}); using local project metrics",
                    e.getMessage());
        }
        return Optional.empty();
    }

    /** Count of ProjectCreated events received asynchronously through RabbitMQ. */
    public long localProjectCount() {
        return dataRepository.countByDataType("PROJECT_CREATED");
    }
}
