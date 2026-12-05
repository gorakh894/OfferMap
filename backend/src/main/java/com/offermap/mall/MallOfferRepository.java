package com.offermap.mall;

import com.offermap.offer.OfferStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface MallOfferRepository extends MongoRepository<MallOffer, String> {
    List<MallOffer> findByMallIdOrderByCreatedAtDesc(String mallId);
    List<MallOffer> findByMallIdAndStatusAndStartDateLessThanEqualAndExpiryDateGreaterThanOrderByCreatedAtDesc(
            String mallId, OfferStatus status, Instant startBeforeOrEqual, Instant expiryAfter
    );
    long countByMallIdAndStatus(String mallId, OfferStatus status);
}
