package com.offermap.organization;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface OrganizationMemberRepository extends MongoRepository<OrganizationMember, String> {
    List<OrganizationMember> findByOrganizationIdOrderByCreatedAtDesc(String organizationId);
    Optional<OrganizationMember> findByOrganizationIdAndInvitedEmailIgnoreCase(String organizationId, String email);
    Optional<OrganizationMember> findByInvitationToken(String token);
}
