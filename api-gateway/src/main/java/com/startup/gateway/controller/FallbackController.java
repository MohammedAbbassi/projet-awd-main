package com.startup.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

@RestController
public class FallbackController {
    @RequestMapping("/fallback/startup-builder")
    public Mono<ResponseEntity<Map<String, Object>>> startupBuilderFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "service", "STARTUP-BUILDER-SERVICE",
                "status", "DEGRADED",
                "message", "Startup Builder is temporarily unavailable. Please retry later.",
                "timestamp", Instant.now().toString()
        )));
    }
}
