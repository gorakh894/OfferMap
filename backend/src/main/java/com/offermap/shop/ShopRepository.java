package com.offermap.shop;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ShopRepository extends MongoRepository<Shop, String> {
    List<Shop> findByOwnerIdOrderByCreatedAtDesc(String ownerId);
    List<Shop> findByOrganizationIdOrderByCreatedAtDesc(String organizationId);
    List<Shop> findByMallIdAndActiveTrueOrderByNameAsc(String mallId);
    List<Shop> findByMallIdOrderByCreatedAtDesc(String mallId);
    Page<Shop> findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus status, Pageable pageable);
    Optional<Shop> findBySlug(String slug);
    long countByVerificationStatus(VerificationStatus status);
    long countByOrganizationId(String organizationId);
    long countByMallId(String mallId);
}
