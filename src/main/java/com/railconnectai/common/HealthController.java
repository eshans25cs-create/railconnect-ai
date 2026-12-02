package com.railconnectai.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    @Value("${railconnect.mode:DEMO}")
    private String operatingMode;

    @GetMapping
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "application", "RAILCONNECT AI",
                "mode", operatingMode,
                "timestamp", Instant.now().toString()
        );
    }
}
