package com.startup.builder.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/** Custom readiness check for the configured application database. */
@Component("startupBuilderDatabase")
public class StartupBuilderDatabaseHealthIndicator implements HealthIndicator {
    private final DataSource dataSource;

    public StartupBuilderDatabaseHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(2)) {
                return Health.up()
                        .withDetail("database", connection.getMetaData().getDatabaseProductName())
                        .withDetail("check", "connection validation")
                        .build();
            }
            return Health.down().withDetail("reason", "Database connection is not valid").build();
        } catch (Exception exception) {
            return Health.down(exception).withDetail("database", "unavailable").build();
        }
    }
}
