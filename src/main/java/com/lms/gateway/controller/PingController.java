package com.lms.gateway.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

@RestController
public class PingController {

    @GetMapping("/ping")
    public Mono<ResponseEntity<Map<String, Object>>> ping() {
        return Mono.just(ResponseEntity.ok(Map.of(
            "service", "lms-api-gateway",
            "status", "PONG",
            "timestamp", Instant.now().toString()
        )));
    }
}
