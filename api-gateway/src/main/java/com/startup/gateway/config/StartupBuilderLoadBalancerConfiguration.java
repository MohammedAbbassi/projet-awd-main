package com.startup.gateway.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

@Configuration
@LoadBalancerClient(
        name = "STARTUP-BUILDER-SERVICE",
        configuration = StartupBuilderRandomLoadBalancerConfig.class
)
public class StartupBuilderLoadBalancerConfiguration {
}
