package com.offermap.common;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

@Document(collection = "audit_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    private String id;

    private String actorId;

    private String actorEmail;

    private String action;

    @Indexed
    private String entityType;

    @Indexed
    private String entityId;

    private Map<String, Object> details;

    private String ipAddress;

    @Indexed
    @Builder.Default
    private Instant createdAt = Instant.now();
}
