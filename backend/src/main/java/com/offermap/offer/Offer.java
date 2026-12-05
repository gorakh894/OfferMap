package com.offermap.offer;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "offers")
@CompoundIndex(name = "idx_offers_active_window", def = "{'status': 1, 'moderationStatus': 1, 'startDate': 1, 'expiryDate': 1}")
@CompoundIndex(name = "idx_offers_shop_status", def = "{'shopId': 1, 'status': 1}")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Offer {

    @Id
    private String id;

    @Indexed
    private String shopId;

    @Indexed
    private String categoryId;

    private String createdBy;

    private String title;

    private String description;

    @Indexed
    private DiscountType discountType;

    private BigDecimal discountValue;

    private String discountLabel;

    private String termsAndConditions;

    private String promoCode;

    private String imageUrl;

    @Indexed
    private Instant startDate;

    @Indexed
    private Instant expiryDate;

    @Indexed
    @Builder.Default
    private OfferStatus status = OfferStatus.DRAFT;

    @Indexed
    @Builder.Default
    private ModerationStatus moderationStatus = ModerationStatus.APPROVED;

    private String moderationNote;

    private String moderatedBy;

    @Indexed
    @Builder.Default
    private boolean featured = false;

    @Builder.Default
    private long viewCount = 0L;

    @Builder.Default
    private long directionsClickCount = 0L;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
