package com.offermap.organization;

import com.offermap.auth.SecurityUser;
import com.offermap.common.AuditService;
import com.offermap.common.SlugUtils;
import com.offermap.common.UrlValidation;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ConflictException;
import com.offermap.exception.ForbiddenException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.notification.EmailService;
import com.offermap.organization.dto.OrganizationDtos.*;
import com.offermap.shop.MemberStatus;
import com.offermap.shop.ShopRepository;
import com.offermap.shop.VerificationStatus;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final ShopRepository shopRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final EmailService emailService;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public OrganizationResponse createOrganization(SecurityUser currentUser, CreateOrganizationRequest request) {
        if (currentUser.getRole() != UserRole.ORGANIZATION_ADMIN && currentUser.getRole() != UserRole.PLATFORM_ADMIN) {
            throw new ForbiddenException("Only organization admins can register an organization");
        }

        Organization org = Organization.builder()
                .name(request.getName().trim())
                .slug(SlugUtils.toUniqueSlug(request.getName()))
                .description(request.getDescription())
                .logoUrl(UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl"))
                .websiteUrl(UrlValidation.sanitizeExternalUrl(request.getWebsiteUrl(), "websiteUrl"))
                .contactEmail(request.getContactEmail().trim().toLowerCase())
                .contactPhone(request.getContactPhone())
                .gstNumber(request.getGstNumber())
                .ownerId(currentUser.getId())
                .verificationStatus(VerificationStatus.PENDING)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        org = organizationRepository.save(org);

        OrganizationMember ownerMember = OrganizationMember.builder()
                .organizationId(org.getId())
                .userId(currentUser.getId())
                .invitedEmail(currentUser.getEmail())
                .role(UserRole.ORGANIZATION_ADMIN.name())
                .status(MemberStatus.ACTIVE)
                .invitedBy(currentUser.getId())
                .joinedAt(Instant.now())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        memberRepository.save(ownerMember);

        auditService.log(currentUser.getId(), currentUser.getEmail(), "ORGANIZATION_CREATED", "ORGANIZATION", org.getId(),
                Map.of("name", org.getName()));

        return toResponse(org, 0);
    }

    public List<OrganizationResponse> getMyOrganizations(SecurityUser currentUser) {
        return organizationRepository.findByOwnerIdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(org -> toResponse(org, shopRepository.countByOrganizationId(org.getId())))
                .toList();
    }

    public OrganizationResponse getOrganization(String id, SecurityUser currentUser) {
        Organization org = organizationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        assertCanAccessOrganization(org, currentUser);
        return toResponse(org, shopRepository.countByOrganizationId(org.getId()));
    }

    public OrganizationResponse updateOrganization(String id, SecurityUser currentUser, UpdateOrganizationRequest request) {
        Organization org = organizationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        assertCanManageOrganization(org, currentUser);

        org.setName(request.getName().trim());
        org.setDescription(request.getDescription());
        org.setLogoUrl(UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl"));
        org.setWebsiteUrl(UrlValidation.sanitizeExternalUrl(request.getWebsiteUrl(), "websiteUrl"));
        org.setContactEmail(request.getContactEmail().trim().toLowerCase());
        org.setContactPhone(request.getContactPhone());
        org.setGstNumber(request.getGstNumber());
        org.setUpdatedAt(Instant.now());

        org = organizationRepository.save(org);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "ORGANIZATION_UPDATED", "ORGANIZATION", org.getId(), Map.of());
        return toResponse(org, shopRepository.countByOrganizationId(org.getId()));
    }

    public OrganizationMemberResponse inviteMember(String orgId, SecurityUser currentUser, InviteMemberRequest request) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        assertCanManageOrganization(org, currentUser);

        String normalizedRole = request.getRole().trim().toUpperCase();
        if (!Set.of("ORGANIZATION_ADMIN", "BRANCH_MANAGER", "STAFF").contains(normalizedRole)) {
            throw new BadRequestException("Invalid organization member role: " + request.getRole());
        }

        String email = request.getEmail().trim().toLowerCase();
        if (memberRepository.findByOrganizationIdAndInvitedEmailIgnoreCase(orgId, email).isPresent()) {
            throw new ConflictException("This email has already been invited to the organization");
        }

        User existingUser = userRepository.findByEmailIgnoreCase(email).orElse(null);
        String token = UUID.randomUUID().toString();
        OrganizationMember member = OrganizationMember.builder()
                .organizationId(org.getId())
                .userId(existingUser != null ? existingUser.getId() : null)
                .invitedEmail(email)
                .role(normalizedRole)
                .invitationToken(token)
                .status(existingUser != null ? MemberStatus.ACTIVE : MemberStatus.PENDING)
                .invitedBy(currentUser.getId())
                .joinedAt(existingUser != null ? Instant.now() : null)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        member = memberRepository.save(member);
        emailService.sendEmail(
                email,
                "Invitation to join " + org.getName() + " on OfferMap",
                "You have been invited as " + request.getRole() + " for " + org.getName() + ". Portal: " + frontendUrl
        );
        auditService.log(currentUser.getId(), currentUser.getEmail(), "ORG_MEMBER_INVITED", "ORGANIZATION", orgId,
                Map.of("invitedEmail", email, "role", request.getRole()));

        return toMemberResponse(member);
    }

    public List<OrganizationMemberResponse> listMembers(String orgId, SecurityUser currentUser) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        assertCanAccessOrganization(org, currentUser);
        return memberRepository.findByOrganizationIdOrderByCreatedAtDesc(orgId)
                .stream()
                .map(OrganizationService::toMemberResponse)
                .toList();
    }

    public void assertCanManageOrganization(Organization org, SecurityUser user) {
        if (user.getRole() == UserRole.PLATFORM_ADMIN) return;
        if (!user.getId().equals(org.getOwnerId()) || user.getRole() != UserRole.ORGANIZATION_ADMIN) {
            throw new ForbiddenException("Only the owning organization admin can manage this organization");
        }
    }

    public void assertCanAccessOrganization(Organization org, SecurityUser user) {
        if (user.getRole() == UserRole.PLATFORM_ADMIN) return;
        if (user.getId().equals(org.getOwnerId())) return;
        boolean isMember = memberRepository.findByOrganizationIdAndInvitedEmailIgnoreCase(org.getId(), user.getEmail())
                .filter(m -> m.getStatus() == MemberStatus.ACTIVE)
                .isPresent();
        if (!isMember) {
            throw new ForbiddenException("You do not have access to this organization");
        }
    }

    public static OrganizationResponse toResponse(Organization org, long branchCount) {
        return OrganizationResponse.builder()
                .id(org.getId())
                .name(org.getName())
                .slug(org.getSlug())
                .description(org.getDescription())
                .logoUrl(org.getLogoUrl())
                .websiteUrl(org.getWebsiteUrl())
                .contactEmail(org.getContactEmail())
                .contactPhone(org.getContactPhone())
                .gstNumber(org.getGstNumber())
                .ownerId(org.getOwnerId())
                .verificationStatus(org.getVerificationStatus())
                .rejectionReason(org.getRejectionReason())
                .branchCount(branchCount)
                .createdAt(org.getCreatedAt())
                .build();
    }

    public static OrganizationMemberResponse toMemberResponse(OrganizationMember m) {
        return OrganizationMemberResponse.builder()
                .id(m.getId())
                .organizationId(m.getOrganizationId())
                .userId(m.getUserId())
                .invitedEmail(m.getInvitedEmail())
                .role(m.getRole())
                .status(m.getStatus())
                .joinedAt(m.getJoinedAt())
                .createdAt(m.getCreatedAt())
                .build();
    }
}
