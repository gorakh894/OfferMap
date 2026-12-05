package com.offermap.common;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
public class HealthController {

    private final MongoTemplate mongoTemplate;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("service", "offermap-backend");
        try {
            Document result = mongoTemplate.executeCommand(new Document("ping", 1));
            status.put("status", "UP");
            status.put("database", "MongoDB");
            status.put("databaseStatus", "UP");
            status.put("dbName", mongoTemplate.getDb().getName());
            status.put("ping", result.get("ok"));
            return ResponseEntity.ok(ApiResponse.ok(status));
        } catch (Exception ex) {
            log.error("Health check failed: MongoDB unreachable", ex);
            status.put("status", "DOWN");
            status.put("database", "MongoDB");
            status.put("databaseStatus", "DOWN");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiResponse.error("Database connectivity check failed", status));
        }
    }
}
