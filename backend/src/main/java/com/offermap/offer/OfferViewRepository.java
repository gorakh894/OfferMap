package com.offermap.offer;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface OfferViewRepository extends MongoRepository<OfferView, String> {
    long countByOfferIdAndEventType(String offerId, OfferViewEventType eventType);
}
