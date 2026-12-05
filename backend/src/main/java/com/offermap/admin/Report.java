package com.offermap.admin;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "reports")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Report {

    @Id
    private String id;

    private String reporterId;

    private String reporterEmail;

    private String targetType;

    private String targetId;

    private String reason;

    private String details;

    @Indexed
    @Builder.Default
    private String status = "OPEN";

    private String resolvedBy;

    private String resolutionNote;

    private Instant resolvedAt;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
