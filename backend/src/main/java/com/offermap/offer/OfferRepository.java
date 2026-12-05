package com.offermap.offer;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface OfferRepository extends MongoRepository<Offer, String> {
    List<Offer> findByShopIdOrderByCreatedAtDesc(String shopId);
    List<Offer> findByShopIdInOrderByCreatedAtDesc(Collection<String> shopIds);

    List<Offer> findByShopIdAndStatusAndModerationStatusAndStartDateLessThanEqualAndExpiryDateGreaterThanOrderByCreatedAtDesc(
            String shopId, OfferStatus status, ModerationStatus moderationStatus, Instant startBeforeOrEqual, Instant expiryAfter
    );

    List<Offer> findByFeaturedTrueAndStatusAndModerationStatusAndStartDateLessThanEqualAndExpiryDateGreaterThanOrderByViewCountDescCreatedAtDesc(
            OfferStatus status, ModerationStatus moderationStatus, Instant startBeforeOrEqual, Instant expiryAfter, Pageable pageable
    );

    List<Offer> findByExpiryDateLessThanEqualAndStatusIn(Instant now, Collection<OfferStatus> statuses);

    long countByStatus(OfferStatus status);
    long countByShopId(String shopId);
    long countByShopIdAndStatus(String shopId, OfferStatus status);
}
