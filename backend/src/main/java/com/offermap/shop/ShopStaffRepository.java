package com.offermap.shop;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ShopStaffRepository extends MongoRepository<ShopStaff, String> {
    List<ShopStaff> findByUserIdAndStatus(String userId, MemberStatus status);
    List<ShopStaff> findByShopIdAndStatusNot(String shopId, MemberStatus status);
    Optional<ShopStaff> findByShopIdAndUserIdAndStatus(String shopId, String userId, MemberStatus status);
    Optional<ShopStaff> findByShopIdAndInvitedEmailIgnoreCase(String shopId, String email);
    Optional<ShopStaff> findByInvitationToken(String token);
    boolean existsByShopIdAndUserIdAndStatus(String shopId, String userId, MemberStatus status);
}
