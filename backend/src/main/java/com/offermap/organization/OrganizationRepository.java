package com.offermap.organization;

import com.offermap.shop.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface OrganizationRepository extends MongoRepository<Organization, String> {
    List<Organization> findByOwnerIdOrderByCreatedAtDesc(String ownerId);
    Page<Organization> findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus status, Pageable pageable);
    long countByVerificationStatus(VerificationStatus status);
}
