package com.offermap.organization;

import com.offermap.shop.VerificationStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "organizations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Organization {

    @Id
    private String id;

    private String name;

    @Indexed(unique = true)
    private String slug;

    private String description;

    private String logoUrl;

    private String websiteUrl;

    private String contactEmail;

    private String contactPhone;

    private String gstNumber;

    @Indexed
    private String ownerId;

    @Indexed
    @Builder.Default
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    private String verifiedBy;

    private Instant verifiedAt;

    private String rejectionReason;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
