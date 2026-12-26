package com.startup.builder.health;

import com.netflix.appinfo.ApplicationInfoManager;
import com.netflix.appinfo.InstanceInfo;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Synchronizes Eureka's registered instance status with Actuator health.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "eureka.client.enabled", havingValue = "true", matchIfMissing = true)
public class EurekaHealthCheckHandlerConfiguration {

    private final ApplicationInfoManager applicationInfoManager;
    private final HealthEndpoint healthEndpoint;

    public EurekaHealthCheckHandlerConfiguration(
            ApplicationInfoManager applicationInfoManager,
            HealthEndpoint healthEndpoint) {
        this.applicationInfoManager = applicationInfoManager;
        this.healthEndpoint = healthEndpoint;
    }

    @Scheduled(fixedDelay = 5000, initialDelay = 10000)
    public void synchronizeEurekaStatus() {
        Status status = healthEndpoint.health().getStatus();
        InstanceInfo.InstanceStatus target = Status.UP.equals(status)
                ? InstanceInfo.InstanceStatus.UP
                : Status.OUT_OF_SERVICE.equals(status)
                    ? InstanceInfo.InstanceStatus.OUT_OF_SERVICE
                    : InstanceInfo.InstanceStatus.DOWN;
        applicationInfoManager.setInstanceStatus(target);
    }
}
