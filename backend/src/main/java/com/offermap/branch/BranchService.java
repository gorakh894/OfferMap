package com.offermap.branch;

import com.offermap.auth.SecurityUser;
import com.offermap.branch.dto.BranchDtos.*;
import com.offermap.common.AuditService;
import com.offermap.common.SlugUtils;
import com.offermap.common.UrlValidation;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ConflictException;
import com.offermap.exception.ForbiddenException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.mall.Mall;
import com.offermap.mall.MallRepository;
import com.offermap.notification.EmailService;
import com.offermap.organization.Organization;
import com.offermap.organization.OrganizationRepository;
import com.offermap.organization.OrganizationService;
import com.offermap.shop.*;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import com.offermap.shop.dto.ShopDtos.UpdateShopRequest;
import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BranchService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationService organizationService;
    private final ShopRepository shopRepository;
    private final ShopStaffRepository shopStaffRepository;
    private final MallRepository mallRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final EmailService emailService;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public ShopResponse createBranch(String organizationId, SecurityUser currentUser, CreateBranchRequest request) {
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        organizationService.assertCanManageOrganization(org, currentUser);

        Mall mall = null;
        if (request.getMallId() != null && !request.getMallId().isBlank()) {
            mall = mallRepository.findById(request.getMallId())
                    .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
        }

        Shop branch = Shop.builder()
                .name(request.getName().trim())
                .slug(SlugUtils.toUniqueSlug(request.getName()))
                .description(request.getDescription())
                .shopType(ShopType.BRANCH)
                .organizationId(org.getId())
                .organizationName(org.getName())
                .mallId(mall != null ? mall.getId() : null)
                .mallName(mall != null ? mall.getName() : null)
                .branchCode(request.getBranchCode())
                .floorNumber(request.getFloorNumber())
                .unitNumber(request.getUnitNumber())
                .address(request.getAddress().trim())
                .area(request.getArea().trim())
                .city(request.getCity().trim())
                .state(request.getState() != null && !request.getState().isBlank() ? request.getState().trim() : "Maharashtra")
                .pincode(request.getPincode())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .phone(request.getPhone())
                .email(request.getEmail())
                .openingHours(request.getOpeningHours())
                .logoUrl(request.getLogoUrl() != null ? UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl") : org.getLogoUrl())
                .coverImageUrl(UrlValidation.sanitizeMediaUrl(request.getCoverImageUrl(), "coverImageUrl"))
                .verificationStatus(VerificationStatus.PENDING)
                .active(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        branch.syncGeoLocation();

        branch = shopRepository.save(branch);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "BRANCH_CREATED", "SHOP", branch.getId(),
                Map.of("organizationId", organizationId));
        return ShopService.toResponse(branch);
    }

    public List<ShopResponse> listBranchesForOrganization(String organizationId, SecurityUser currentUser) {
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        organizationService.assertCanAccessOrganization(org, currentUser);
        return shopRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId)
                .stream()
                .map(ShopService::toResponse)
                .toList();
    }

    public List<ShopResponse> getMyBranches(SecurityUser currentUser) {
        if (currentUser.getRole() == UserRole.ORGANIZATION_ADMIN) {
            return organizationRepository.findByOwnerIdOrderByCreatedAtDesc(currentUser.getId())
                    .stream()
                    .flatMap(org -> shopRepository.findByOrganizationIdOrderByCreatedAtDesc(org.getId()).stream())
                    .map(ShopService::toResponse)
                    .toList();
        }
        if (currentUser.getRole() == UserRole.BRANCH_MANAGER) {
            List<String> shopIds = shopStaffRepository.findByUserIdAndStatus(currentUser.getId(), MemberStatus.ACTIVE)
                    .stream()
                    .map(ShopStaff::getShopId)
                    .toList();
            return shopRepository.findAllById(shopIds)
                    .stream()
                    .filter(s -> s.getShopType() == ShopType.BRANCH)
                    .map(ShopService::toResponse)
                    .toList();
        }
        throw new ForbiddenException("Only organization admins or branch managers can access branches");
    }

    public ShopResponse getBranch(String branchId, SecurityUser currentUser) {
        Shop branch = loadBranch(branchId);
        assertCanAccessBranch(branch, currentUser);
        return ShopService.toResponse(branch);
    }

    public ShopResponse updateBranch(String branchId, SecurityUser currentUser, UpdateShopRequest request) {
        Shop branch = loadBranch(branchId);
        if (branch.getOrganizationId() == null) {
            throw new BadRequestException("Shop does not belong to an organization");
        }
        Organization org = organizationRepository.findById(branch.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        organizationService.assertCanManageOrganization(org, currentUser);

        branch.setName(request.getName().trim());
        branch.setDescription(request.getDescription());
        branch.setFloorNumber(request.getFloorNumber());
        branch.setUnitNumber(request.getUnitNumber());
        branch.setAddress(request.getAddress().trim());
        branch.setArea(request.getArea().trim());
        branch.setCity(request.getCity().trim());
        if (request.getState() != null && !request.getState().isBlank()) {
            branch.setState(request.getState().trim());
        }
        branch.setPincode(request.getPincode());
        branch.setLatitude(request.getLatitude());
        branch.setLongitude(request.getLongitude());
        branch.syncGeoLocation();
        branch.setPhone(request.getPhone());
        branch.setEmail(request.getEmail());
        branch.setOpeningHours(request.getOpeningHours());
        branch.setLogoUrl(UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl"));
        branch.setCoverImageUrl(UrlValidation.sanitizeMediaUrl(request.getCoverImageUrl(), "coverImageUrl"));
        if (request.getActive() != null) {
            branch.setActive(request.getActive());
        }
        branch.setUpdatedAt(Instant.now());

        branch = shopRepository.save(branch);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "BRANCH_UPDATED", "SHOP", branch.getId(), Map.of());
        return ShopService.toResponse(branch);
    }

    public BranchStaffResponse assignManager(String branchId, SecurityUser currentUser, AssignBranchManagerRequest request) {
        Shop branch = loadBranch(branchId);
        Organization org = organizationRepository.findById(branch.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        organizationService.assertCanManageOrganization(org, currentUser);

        String email = request.getEmail().trim().toLowerCase();
        var existingStaff = shopStaffRepository.findByShopIdAndInvitedEmailIgnoreCase(branchId, email);
        if (existingStaff.isPresent() && existingStaff.get().getStatus() != MemberStatus.REVOKED) {
            throw new ConflictException("This email is already assigned or invited to this branch");
        }

        User existingUser = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existingUser != null && existingUser.getRole() != UserRole.BRANCH_MANAGER) {
            throw new ConflictException("User exists with role " + existingUser.getRole() + " and cannot be assigned as BRANCH_MANAGER");
        }

        String token = UUID.randomUUID().toString();
        ShopStaff staff = existingStaff.orElseGet(() -> ShopStaff.builder()
                .shopId(branch.getId())
                .shopName(branch.getName())
                .invitedEmail(email)
                .createdAt(Instant.now())
                .build());
        staff.setShopName(branch.getName());
        staff.setUserId(existingUser != null ? existingUser.getId() : null);
        staff.setUserFullName(existingUser != null ? existingUser.getFullName() : null);
        staff.setStaffRole(request.getStaffRole() != null ? request.getStaffRole() : StaffRole.BRANCH_MANAGER);
        staff.setInvitationToken(token);
        staff.setStatus(existingUser != null ? MemberStatus.ACTIVE : MemberStatus.PENDING);
        staff.setAssignedBy(currentUser.getId());
        staff.setUpdatedAt(Instant.now());

        staff = shopStaffRepository.save(staff);

        String inviteLink = frontendUrl + "/branch/accept-invitation?token=" + token;
        emailService.sendEmail(
                email,
                "Branch Manager Invitation — " + branch.getName(),
                "You have been assigned to manage " + branch.getName() + " on OfferMap. Accept here: " + inviteLink
        );
        auditService.log(currentUser.getId(), currentUser.getEmail(), "BRANCH_MANAGER_ASSIGNED", "SHOP", branchId,
                Map.of("managerEmail", email, "status", staff.getStatus().name()));

        return toStaffResponse(staff);
    }

    public List<BranchStaffResponse> listBranchManagers(String branchId, SecurityUser currentUser) {
        Shop branch = loadBranch(branchId);
        assertCanAccessBranch(branch, currentUser);
        return shopStaffRepository.findByShopIdAndStatusNot(branchId, MemberStatus.REVOKED)
                .stream()
                .map(BranchService::toStaffResponse)
                .toList();
    }

    public void removeBranchManager(String branchId, String staffId, SecurityUser currentUser) {
        Shop branch = loadBranch(branchId);
        Organization org = organizationRepository.findById(branch.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        organizationService.assertCanManageOrganization(org, currentUser);
        ShopStaff staff = shopStaffRepository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff assignment not found"));
        if (!branchId.equals(staff.getShopId())) {
            throw new ForbiddenException("Staff record does not belong to this branch");
        }
        staff.setStatus(MemberStatus.REVOKED);
        staff.setUpdatedAt(Instant.now());
        shopStaffRepository.save(staff);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "BRANCH_MANAGER_REMOVED", "SHOP", branchId,
                Map.of("staffId", staffId));
    }

    public BranchStaffResponse acceptInvitation(AcceptInvitationRequest request, SecurityUser currentUser) {
        ShopStaff staff = shopStaffRepository.findByInvitationToken(request.getToken())
                .orElseThrow(() -> new BadRequestException("Invalid invitation token"));
        if (staff.getStatus() == MemberStatus.REVOKED) {
            throw new ForbiddenException("This invitation has been revoked");
        }

        Shop branch = shopRepository.findById(staff.getShopId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));

        User user;
        if (currentUser != null) {
            if (!currentUser.getEmail().equalsIgnoreCase(staff.getInvitedEmail())) {
                throw new ForbiddenException("This invitation was sent to a different email address");
            }
            user = userRepository.findById(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        } else {
            user = userRepository.findByEmailIgnoreCase(staff.getInvitedEmail()).orElse(null);
            if (user == null) {
                if (request.getFullName() == null || request.getFullName().isBlank()
                        || request.getPassword() == null || request.getPassword().isBlank()) {
                    throw new BadRequestException("Full name and password are required to create your branch manager account");
                }
                user = userRepository.save(User.builder()
                        .email(staff.getInvitedEmail().toLowerCase())
                        .passwordHash(passwordEncoder.encode(request.getPassword()))
                        .fullName(request.getFullName().trim())
                        .role(UserRole.BRANCH_MANAGER)
                        .status(AccountStatus.ACTIVE)
                        .emailVerified(true)
                        .preferredCity(branch.getCity())
                        .createdAt(Instant.now())
                        .updatedAt(Instant.now())
                        .build());
            }
        }

        staff.setUserId(user.getId());
        staff.setUserFullName(user.getFullName());
        staff.setStatus(MemberStatus.ACTIVE);
        staff.setUpdatedAt(Instant.now());
        staff = shopStaffRepository.save(staff);
        auditService.log(user.getId(), user.getEmail(), "BRANCH_INVITATION_ACCEPTED", "SHOP", branch.getId(), Map.of());
        return toStaffResponse(staff);
    }

    public void assertCanAccessBranch(Shop branch, SecurityUser user) {
        if (user.getRole() == UserRole.PLATFORM_ADMIN) return;
        if (branch.getOrganizationId() != null) {
            Organization org = organizationRepository.findById(branch.getOrganizationId()).orElse(null);
            if (org != null && user.getId().equals(org.getOwnerId())) return;
        }
        boolean assigned = shopStaffRepository.existsByShopIdAndUserIdAndStatus(branch.getId(), user.getId(), MemberStatus.ACTIVE);
        if (!assigned) {
            throw new ForbiddenException("You do not have access to this branch");
        }
    }

    private Shop loadBranch(String branchId) {
        Shop shop = shopRepository.findById(branchId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        if (shop.getShopType() != ShopType.BRANCH) {
            throw new BadRequestException("Specified shop is not an organization branch");
        }
        return shop;
    }

    public static BranchStaffResponse toStaffResponse(ShopStaff s) {
        return BranchStaffResponse.builder()
                .id(s.getId())
                .shopId(s.getShopId())
                .shopName(s.getShopName())
                .userId(s.getUserId())
                .userFullName(s.getUserFullName())
                .invitedEmail(s.getInvitedEmail())
                .staffRole(s.getStaffRole())
                .status(s.getStatus())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
