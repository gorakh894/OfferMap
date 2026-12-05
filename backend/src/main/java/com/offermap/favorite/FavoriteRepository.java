package com.offermap.favorite;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends MongoRepository<Favorite, String> {
    List<Favorite> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<Favorite> findByUserIdAndOfferId(String userId, String offerId);
    boolean existsByUserIdAndOfferId(String userId, String offerId);
    void deleteByUserIdAndOfferId(String userId, String offerId);
}
