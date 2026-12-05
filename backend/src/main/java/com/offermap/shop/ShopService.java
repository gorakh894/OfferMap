package com.offermap.shop;

import com.offermap.auth.SecurityUser;
import com.offermap.common.AuditService;
import com.offermap.common.PageResponse;
import com.offermap.common.SlugUtils;
import com.offermap.common.UrlValidation;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ForbiddenException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.mall.Mall;
import com.offermap.mall.MallRepository;
import com.offermap.offer.NearbyOfferRepository;
import com.offermap.organization.Organization;
import com.offermap.organization.OrganizationRepository;
import com.offermap.shop.dto.ShopDtos.*;
import com.offermap.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ShopService {

    private final ShopRepository shopRepository;
    private final ShopStaffRepository shopStaffRepository;
    private final MallRepository mallRepository;
    private final OrganizationRepository organizationRepository;
    private final NearbyOfferRepository nearbyOfferRepository;
    private final AuditService auditService;

    public ShopResponse createShop(SecurityUser currentUser, CreateShopRequest request) {
        if (currentUser.getRole() != UserRole.INDEPENDENT_RETAILER
                && currentUser.getRole() != UserRole.MALL_ADMIN
                && currentUser.getRole() != UserRole.PLATFORM_ADMIN) {
            throw new ForbiddenException("Only independent retailers or mall admins can create shops directly");
        }

        Mall mall = null;
        ShopType shopType = ShopType.INDEPENDENT;
        if (request.getMallId() != null && !request.getMallId().isBlank()) {
            mall = mallRepository.findById(request.getMallId())
                    .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
            boolean canAttach = mall.getVerificationStatus() == VerificationStatus.VERIFIED
                    || currentUser.getId().equals(mall.getAdminUserId())
                    || currentUser.getRole() == UserRole.PLATFORM_ADMIN;
            if (!canAttach) {
                throw new ForbiddenException("Cannot attach a store to an unverified mall you do not administer");
            }
            shopType = ShopType.MALL_STORE;
        }

        Shop shop = Shop.builder()
                .name(request.getName().trim())
                .slug(SlugUtils.toUniqueSlug(request.getName()))
                .description(request.getDescription())
                .shopType(shopType)
                .ownerId(currentUser.getId())
                .mallId(mall != null ? mall.getId() : null)
                .mallName(mall != null ? mall.getName() : null)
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
                .logoUrl(UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl"))
                .coverImageUrl(UrlValidation.sanitizeMediaUrl(request.getCoverImageUrl(), "coverImageUrl"))
                .galleryImages(request.getGalleryImages() != null ? new ArrayList<>(request.getGalleryImages()) : new ArrayList<>())
                .verificationStatus(VerificationStatus.PENDING)
                .active(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        shop.syncGeoLocation();

        shop = shopRepository.save(shop);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "SHOP_CREATED", "SHOP", shop.getId(),
                Map.of("shopType", shop.getShopType().name(), "city", shop.getCity()));
        return toResponse(shop);
    }

    public PageResponse<ShopResponse> getNearbyShops(
            double latitude, double longitude, double radiusKm, String city, String area, int page, int size
    ) {
        return nearbyOfferRepository.findNearbyShops(
                latitude, longitude, radiusKm, city, area, Math.max(0, page), Math.min(Math.max(1, size), 50)
        );
    }

    public ShopResponse getShop(String id, SecurityUser viewer) {
        Shop shop = shopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));

        if (shop.getVerificationStatus() == VerificationStatus.VERIFIED && shop.isActive()) {
            return toResponse(shop);
        }

        if (viewer == null || !canViewUnverifiedShop(shop, viewer)) {
            throw new ResourceNotFoundException("Shop not found");
        }
        return toResponse(shop);
    }

    public ShopResponse updateShop(String id, SecurityUser currentUser, UpdateShopRequest request) {
        Shop shop = shopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));

        assertCanManageShopDetails(shop, currentUser);

        shop.setName(request.getName().trim());
        shop.setDescription(request.getDescription());
        shop.setFloorNumber(request.getFloorNumber());
        shop.setUnitNumber(request.getUnitNumber());
        shop.setAddress(request.getAddress().trim());
        shop.setArea(request.getArea().trim());
        shop.setCity(request.getCity().trim());
        if (request.getState() != null && !request.getState().isBlank()) {
            shop.setState(request.getState().trim());
        }
        shop.setPincode(request.getPincode());
        shop.setLatitude(request.getLatitude());
        shop.setLongitude(request.getLongitude());
        shop.syncGeoLocation();
        shop.setPhone(request.getPhone());
        shop.setEmail(request.getEmail());
        shop.setOpeningHours(request.getOpeningHours());
        shop.setLogoUrl(UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl"));
        shop.setCoverImageUrl(UrlValidation.sanitizeMediaUrl(request.getCoverImageUrl(), "coverImageUrl"));
        if (request.getGalleryImages() != null) {
            shop.setGalleryImages(new ArrayList<>(request.getGalleryImages()));
        }
        if (request.getActive() != null) {
            shop.setActive(request.getActive());
        }
        shop.setUpdatedAt(Instant.now());

        shop = shopRepository.save(shop);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "SHOP_UPDATED", "SHOP", shop.getId(), Map.of());
        return toResponse(shop);
    }

    public ShopResponse submitForVerification(String id, SecurityUser currentUser) {
        Shop shop = shopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));

        assertCanManageShopDetails(shop, currentUser);

        if (shop.getVerificationStatus() == VerificationStatus.VERIFIED) {
            throw new BadRequestException("Shop is already verified");
        }
        if (shop.getVerificationStatus() == VerificationStatus.SUSPENDED) {
            throw new ForbiddenException("Suspended shops cannot resubmit verification directly");
        }

        shop.setVerificationStatus(VerificationStatus.PENDING);
        shop.setRejectionReason(null);
        shop.setUpdatedAt(Instant.now());
        shop = shopRepository.save(shop);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "SHOP_VERIFICATION_SUBMITTED", "SHOP", shop.getId(), Map.of());
        return toResponse(shop);
    }

    public List<ShopResponse> getMyShops(SecurityUser currentUser) {
        if (currentUser.getRole() == UserRole.BRANCH_MANAGER) {
            List<String> branchIds = shopStaffRepository.findByUserIdAndStatus(currentUser.getId(), MemberStatus.ACTIVE)
                    .stream().map(ShopStaff::getShopId).toList();
            return shopRepository.findAllById(branchIds).stream().map(ShopService::toResponse).toList();
        }
        return shopRepository.findByOwnerIdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(ShopService::toResponse)
                .toList();
    }

    public boolean canViewUnverifiedShop(Shop shop, SecurityUser user) {
        if (user.getRole() == UserRole.PLATFORM_ADMIN) return true;
        if (user.getId().equals(shop.getOwnerId())) return true;
        if (shop.getOrganizationId() != null) {
            Organization org = organizationRepository.findById(shop.getOrganizationId()).orElse(null);
            if (org != null && user.getId().equals(org.getOwnerId())) return true;
        }
        if (shop.getMallId() != null) {
            Mall mall = mallRepository.findById(shop.getMallId()).orElse(null);
            if (mall != null && user.getId().equals(mall.getAdminUserId())) return true;
        }
        return shopStaffRepository.existsByShopIdAndUserIdAndStatus(shop.getId(), user.getId(), MemberStatus.ACTIVE);
    }

    public void assertCanManageShopDetails(Shop shop, SecurityUser user) {
        if (user.getRole() == UserRole.PLATFORM_ADMIN) return;

        if (shop.getShopType() == ShopType.BRANCH) {
            Organization org = shop.getOrganizationId() != null
                    ? organizationRepository.findById(shop.getOrganizationId()).orElse(null)
                    : null;
            boolean isOrgOwner = org != null && user.getId().equals(org.getOwnerId());
            if (isOrgOwner && user.getRole() == UserRole.ORGANIZATION_ADMIN) return;
            throw new ForbiddenException("Only the owning organization admin can modify branch details");
        }

        boolean isOwner = user.getId().equals(shop.getOwnerId());
        boolean isMallAdmin = false;
        if (shop.getMallId() != null) {
            Mall mall = mallRepository.findById(shop.getMallId()).orElse(null);
            isMallAdmin = mall != null && user.getId().equals(mall.getAdminUserId());
        }
        if (!isOwner && !isMallAdmin) {
            throw new ForbiddenException("You do not have permission to manage this shop");
        }
    }

    public void assertCanPublishOffersForShop(Shop shop, SecurityUser user) {
        if (user.getRole() == UserRole.PLATFORM_ADMIN) return;

        if (shop.getShopType() == ShopType.BRANCH) {
            if (user.getRole() == UserRole.ORGANIZATION_ADMIN) {
                throw new ForbiddenException("Organization admins manage branches and cannot publish branch-specific offers directly");
            }
            boolean assigned = shopStaffRepository.existsByShopIdAndUserIdAndStatus(shop.getId(), user.getId(), MemberStatus.ACTIVE);
            if (!assigned) {
                throw new ForbiddenException("You are not assigned as manager for this branch");
            }
            return;
        }

        boolean isOwner = user.getId().equals(shop.getOwnerId());
        boolean assigned = shopStaffRepository.existsByShopIdAndUserIdAndStatus(shop.getId(), user.getId(), MemberStatus.ACTIVE);
        if (!isOwner && !assigned) {
            throw new ForbiddenException("You do not have permission to manage offers for this shop");
        }
    }

    public static ShopResponse toResponse(Shop shop) {
        return ShopResponse.builder()
                .id(shop.getId())
                .name(shop.getName())
                .slug(shop.getSlug())
                .description(shop.getDescription())
                .shopType(shop.getShopType())
                .ownerId(shop.getOwnerId())
                .organizationId(shop.getOrganizationId())
                .organizationName(shop.getOrganizationName())
                .mallId(shop.getMallId())
                .mallName(shop.getMallName())
                .branchCode(shop.getBranchCode())
                .floorNumber(shop.getFloorNumber())
                .unitNumber(shop.getUnitNumber())
                .address(shop.getAddress())
                .area(shop.getArea())
                .city(shop.getCity())
                .state(shop.getState())
                .pincode(shop.getPincode())
                .latitude(shop.getLatitude())
                .longitude(shop.getLongitude())
                .phone(shop.getPhone())
                .email(shop.getEmail())
                .openingHours(shop.getOpeningHours())
                .logoUrl(shop.getLogoUrl())
                .coverImageUrl(shop.getCoverImageUrl())
                .galleryImages(shop.getGalleryImages())
                .verificationStatus(shop.getVerificationStatus())
                .rejectionReason(shop.getRejectionReason())
                .active(shop.isActive())
                .createdAt(shop.getCreatedAt())
                .build();
    }
}
