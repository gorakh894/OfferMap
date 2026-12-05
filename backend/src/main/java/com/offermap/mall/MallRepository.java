package com.offermap.mall;

import com.offermap.shop.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MallRepository extends MongoRepository<Mall, String> {
    List<Mall> findByAdminUserIdOrderByCreatedAtDesc(String adminUserId);
    List<Mall> findByVerificationStatusOrderByNameAsc(VerificationStatus status);
    Page<Mall> findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus status, Pageable pageable);
    Optional<Mall> findBySlug(String slug);
    long countByVerificationStatus(VerificationStatus status);
}
