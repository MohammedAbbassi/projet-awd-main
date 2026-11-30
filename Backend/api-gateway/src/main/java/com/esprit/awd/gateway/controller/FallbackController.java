package com.esprit.awd.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

/**
 * Controleur de fallback de Circuit Breaker pour l'ensemble des microservices Tijara360.
 * Se declenche lorsqu'un microservice en aval devient indisponible ou depasse le timeout.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    private static final Map<String, String> SERVICE_LABELS = Map.of(
            "identity", "Identity & Access",
            "startup", "Startup Builder",
            "brand", "Brand Studio",
            "store", "Store Manager",
            "order-inventory", "Order & Inventory",
            "marketing", "Marketing Studio",
            "analytics", "Analytics",
            "ai-assistant", "AI Business Assistant"
    );

    @RequestMapping("/{service}")
    public Mono<ResponseEntity<Map<String, Object>>> fallback(@PathVariable String service) {
        String label = SERVICE_LABELS.getOrDefault(service, service);
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp", Instant.now().toString(),
                "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                "error", "Service Unavailable",
                "service", service,
                "message", "Le microservice " + label + " est temporairement indisponible. Circuit Breaker active.",
                "degraded", true
        )));
    }
}
