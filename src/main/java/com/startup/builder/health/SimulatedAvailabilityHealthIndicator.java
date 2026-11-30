package com.startup.builder.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Controlled availability switch for verifying Actuator and Eureka health propagation.
 * Create data/health-down.flag to simulate DOWN; remove it to restore UP.
 */
@Component("simulatedAvailability")
public class SimulatedAvailabilityHealthIndicator implements HealthIndicator {

    private static final Path DOWN_FLAG = Path.of("data", "health-down.flag");

    @Override
    public Health health() {
        if (Files.exists(DOWN_FLAG)) {
            return Health.down()
                    .withDetail("mode", "controlled-test")
                    .withDetail("flag", DOWN_FLAG.toString())
                    .withDetail("instruction", "Remove the flag file to restore UP")
                    .build();
        }

        return Health.up()
                .withDetail("mode", "normal")
                .withDetail("flag", DOWN_FLAG.toString())
                .build();
    }
}
