package com.startup.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class StartupApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(StartupApiGatewayApplication.class, args);
    }
}
