package com.offermap.favorite;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "favorites")
@CompoundIndex(name = "uq_favorite_user_offer", def = "{'userId': 1, 'offerId': 1}", unique = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Favorite {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String offerId;

    @Builder.Default
    private Instant createdAt = Instant.now();
}
