package com.startup.builder.config;

import com.startup.builder.repository.StartupProjectRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom Spring Boot Actuator HealthIndicator (Observability Workshop).
 * Reports project count and database availability under /actuator/health.
 */
@Component("startupBuilder")
public class StartupBuilderHealthIndicator implements HealthIndicator {

    private final StartupProjectRepository projectRepository;

    public StartupBuilderHealthIndicator(StartupProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    public Health health() {
        try {
            long projectCount = projectRepository.count();
            return Health.up()
                    .withDetail("service", "startup-builder-service")
                    .withDetail("projectsCount", projectCount)
                    .build();
        } catch (Exception ex) {
            return Health.down(ex)
                    .withDetail("service", "startup-builder-service")
                    .build();
        }
    }
}
