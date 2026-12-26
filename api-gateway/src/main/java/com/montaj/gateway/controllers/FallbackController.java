package com.montaj.gateway.controllers;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Fallback of the Circuit Breaker.
 * When a microservice is down (or too slow), the API Gateway does not fail with an error page:
 * it forwards the request here and the client gets a clear 503 message.
 * The other microservices keep working normally.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/order-service")
    public ResponseEntity<Map<String, Object>> orderServiceFallback() {
        return unavailable("Order Service is not available right now, please try again later");
    }

    @RequestMapping("/stage-service")
    public ResponseEntity<Map<String, Object>> stageServiceFallback() {
        return unavailable("Stage Service is not available right now, please try again later");
    }

    @RequestMapping("/ai-montage-service")
    public ResponseEntity<Map<String, Object>> aiMontageServiceFallback() {
        return unavailable("AI Montage Service is not available right now, please try again later");
    }

    private ResponseEntity<Map<String, Object>> unavailable(String message) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "status", 503,
                "error", "Service Unavailable",
                "message", message));
    }
}
