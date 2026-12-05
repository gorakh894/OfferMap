package com.offermap.shop;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "shop_staff")
@CompoundIndex(name = "uq_shop_staff_email", def = "{'shopId': 1, 'invitedEmail': 1}", unique = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShopStaff {

    @Id
    private String id;

    @Indexed
    private String shopId;

    private String shopName;

    @Indexed
    private String userId;

    private String userFullName;

    private String invitedEmail;

    private StaffRole staffRole;

    @Indexed(unique = true, sparse = true)
    private String invitationToken;

    @Builder.Default
    private MemberStatus status = MemberStatus.ACTIVE;

    private String assignedBy;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
