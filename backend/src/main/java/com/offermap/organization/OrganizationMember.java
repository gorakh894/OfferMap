package com.offermap.organization;

import com.offermap.shop.MemberStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "organization_members")
@CompoundIndex(name = "uq_org_member_email", def = "{'organizationId': 1, 'invitedEmail': 1}", unique = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationMember {

    @Id
    private String id;

    @Indexed
    private String organizationId;

    @Indexed
    private String userId;

    private String invitedEmail;

    private String role;

    @Indexed(unique = true, sparse = true)
    private String invitationToken;

    @Builder.Default
    private MemberStatus status = MemberStatus.PENDING;

    private String invitedBy;

    private Instant joinedAt;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
