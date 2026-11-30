package com.esprit.awd.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

/**
 * Controleur de fallback de Circuit Breaker (Bonus Atelier 6)
 * Se declenche lorsque le microservice en aval devient indisponible.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/identity")
    public Mono<ResponseEntity<Map<String, Object>>> identityFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp", Instant.now().toString(),
                "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                "error", "Service Unavailable",
                "message", "Le microservice Identity & Access est temporairement indisponible. Circuit Breaker active.",
                "degraded", true
        )));
    }
}
