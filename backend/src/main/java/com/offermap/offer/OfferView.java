package com.offermap.offer;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "offer_views")
@CompoundIndex(name = "idx_offer_views_event", def = "{'offerId': 1, 'eventType': 1, 'createdAt': -1}")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OfferView {

    @Id
    private String id;

    @Indexed
    private String offerId;

    private String userId;

    private OfferViewEventType eventType;

    private String viewerIpHash;

    @Builder.Default
    private Instant createdAt = Instant.now();
}
