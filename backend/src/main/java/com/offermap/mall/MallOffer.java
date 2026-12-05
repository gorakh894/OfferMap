package com.offermap.mall;

import com.offermap.offer.OfferStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "mall_offers")
@CompoundIndex(name = "idx_mall_offers_window", def = "{'mallId': 1, 'status': 1, 'startDate': 1, 'expiryDate': 1}")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MallOffer {

    @Id
    private String id;

    @Indexed
    private String mallId;

    private String mallName;

    private String mallArea;

    private String mallCity;

    private String categoryId;

    private String categoryName;

    private String createdBy;

    private String title;

    private String description;

    private String bannerLabel;

    private String termsAndConditions;

    private String imageUrl;

    private Instant startDate;

    private Instant expiryDate;

    @Indexed
    @Builder.Default
    private OfferStatus status = OfferStatus.ACTIVE;

    @Builder.Default
    private long viewCount = 0L;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
