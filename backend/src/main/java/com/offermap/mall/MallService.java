package com.offermap.mall;

import com.offermap.auth.SecurityUser;
import com.offermap.category.Category;
import com.offermap.category.CategoryRepository;
import com.offermap.common.AuditService;
import com.offermap.common.SlugUtils;
import com.offermap.common.UrlValidation;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ForbiddenException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.mall.dto.MallDtos.*;
import com.offermap.offer.OfferStatus;
import com.offermap.shop.*;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MallService {

    private final MallRepository mallRepository;
    private final MallOfferRepository mallOfferRepository;
    private final ShopRepository shopRepository;
    private final ShopStaffRepository shopStaffRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public MallResponse createMall(SecurityUser currentUser, MallRequest request) {
        if (currentUser.getRole() != UserRole.MALL_ADMIN && currentUser.getRole() != UserRole.PLATFORM_ADMIN) {
            throw new ForbiddenException("Only mall admins can register a shopping mall");
        }

        Mall mall = Mall.builder()
                .name(request.getName().trim())
                .slug(SlugUtils.toUniqueSlug(request.getName()))
                .description(request.getDescription())
                .address(request.getAddress().trim())
                .area(request.getArea().trim())
                .city(request.getCity().trim())
                .state(request.getState() != null && !request.getState().isBlank() ? request.getState().trim() : "Maharashtra")
                .pincode(request.getPincode())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .logoUrl(UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl"))
                .coverImageUrl(UrlValidation.sanitizeMediaUrl(request.getCoverImageUrl(), "coverImageUrl"))
                .openingHours(request.getOpeningHours())
                .contactPhone(request.getContactPhone())
                .adminUserId(currentUser.getId())
                .verificationStatus(VerificationStatus.PENDING)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        mall.syncGeoLocation();

        mall = mallRepository.save(mall);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "MALL_CREATED", "MALL", mall.getId(),
                Map.of("name", mall.getName(), "city", mall.getCity()));
        return toResponse(mall);
    }

    public List<MallResponse> listPublicMalls() {
        return mallRepository.findByVerificationStatusOrderByNameAsc(VerificationStatus.VERIFIED)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<MallResponse> listMyMalls(SecurityUser currentUser) {
        return mallRepository.findByAdminUserIdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public MallResponse getMall(String id, SecurityUser viewer) {
        Mall mall = mallRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
        if (mall.getVerificationStatus() == VerificationStatus.VERIFIED) {
            return toResponse(mall);
        }
        if (viewer == null || (!viewer.getId().equals(mall.getAdminUserId()) && viewer.getRole() != UserRole.PLATFORM_ADMIN)) {
            throw new ResourceNotFoundException("Mall not found");
        }
        return toResponse(mall);
    }

    public MallResponse updateMall(String id, SecurityUser currentUser, MallRequest request) {
        Mall mall = mallRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
        assertCanManageMall(mall, currentUser);

        mall.setName(request.getName().trim());
        mall.setDescription(request.getDescription());
        mall.setAddress(request.getAddress().trim());
        mall.setArea(request.getArea().trim());
        mall.setCity(request.getCity().trim());
        if (request.getState() != null && !request.getState().isBlank()) {
            mall.setState(request.getState().trim());
        }
        mall.setPincode(request.getPincode());
        mall.setLatitude(request.getLatitude());
        mall.setLongitude(request.getLongitude());
        mall.syncGeoLocation();
        mall.setLogoUrl(UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl"));
        mall.setCoverImageUrl(UrlValidation.sanitizeMediaUrl(request.getCoverImageUrl(), "coverImageUrl"));
        mall.setOpeningHours(request.getOpeningHours());
        mall.setContactPhone(request.getContactPhone());
        mall.setUpdatedAt(Instant.now());

        mall = mallRepository.save(mall);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "MALL_UPDATED", "MALL", mall.getId(), Map.of());
        return toResponse(mall);
    }

    public ShopResponse addStoreToMall(String mallId, SecurityUser currentUser, MallStoreRequest request) {
        Mall mall = mallRepository.findById(mallId)
                .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
        assertCanManageMall(mall, currentUser);

        String ownerId = mall.getAdminUserId();
        User mgrUser = null;
        if (request.getManagerEmail() != null && !request.getManagerEmail().isBlank()) {
            mgrUser = userRepository.findByEmailIgnoreCase(request.getManagerEmail().trim()).orElse(null);
            if (mgrUser != null) {
                ownerId = mgrUser.getId();
            }
        }

        Shop store = Shop.builder()
                .name(request.getName().trim())
                .slug(SlugUtils.toUniqueSlug(request.getName()))
                .description(request.getDescription())
                .shopType(ShopType.MALL_STORE)
                .ownerId(ownerId)
                .mallId(mall.getId())
                .mallName(mall.getName())
                .floorNumber(request.getFloorNumber())
                .unitNumber(request.getUnitNumber())
                .address(mall.getAddress())
                .area(mall.getArea())
                .city(mall.getCity())
                .state(mall.getState())
                .pincode(mall.getPincode())
                .latitude(mall.getLatitude())
                .longitude(mall.getLongitude())
                .phone(request.getPhone())
                .email(request.getEmail())
                .openingHours(request.getOpeningHours() != null ? request.getOpeningHours() : mall.getOpeningHours())
                .logoUrl(UrlValidation.sanitizeMediaUrl(request.getLogoUrl(), "logoUrl"))
                .verificationStatus(mall.getVerificationStatus() == VerificationStatus.VERIFIED
                        ? VerificationStatus.VERIFIED : VerificationStatus.PENDING)
                .active(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        store.syncGeoLocation();

        store = shopRepository.save(store);

        if (request.getManagerEmail() != null && !request.getManagerEmail().isBlank()) {
            String email = request.getManagerEmail().trim().toLowerCase();
            shopStaffRepository.save(ShopStaff.builder()
                    .shopId(store.getId())
                    .shopName(store.getName())
                    .userId(mgrUser != null ? mgrUser.getId() : null)
                    .userFullName(mgrUser != null ? mgrUser.getFullName() : null)
                    .invitedEmail(email)
                    .staffRole(StaffRole.STORE_MANAGER)
                    .invitationToken(UUID.randomUUID().toString())
                    .status(mgrUser != null ? MemberStatus.ACTIVE : MemberStatus.PENDING)
                    .assignedBy(mall.getAdminUserId())
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build());
        }

        auditService.log(currentUser.getId(), currentUser.getEmail(), "MALL_STORE_ADDED", "SHOP", store.getId(),
                Map.of("mallId", mallId));
        return ShopService.toResponse(store);
    }

    public List<ShopResponse> listMallStores(String mallId, SecurityUser viewer) {
        Mall mall = mallRepository.findById(mallId)
                .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
        boolean isManager = viewer != null && (viewer.getId().equals(mall.getAdminUserId()) || viewer.getRole() == UserRole.PLATFORM_ADMIN);
        List<Shop> shops = isManager
                ? shopRepository.findByMallIdOrderByCreatedAtDesc(mallId)
                : shopRepository.findByMallIdAndActiveTrueOrderByNameAsc(mallId).stream()
                .filter(s -> s.getVerificationStatus() == VerificationStatus.VERIFIED).toList();
        return shops.stream().map(ShopService::toResponse).toList();
    }

    public MallOfferResponse createMallOffer(String mallId, SecurityUser currentUser, MallOfferRequest request) {
        Mall mall = mallRepository.findById(mallId)
                .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
        assertCanManageMall(mall, currentUser);

        if (!request.getExpiryDate().isAfter(request.getStartDate())) {
            throw new BadRequestException("Expiry date must be after start date");
        }
        OfferStatus status = request.getStatus() != null ? request.getStatus() : OfferStatus.ACTIVE;
        if (status == OfferStatus.ACTIVE && mall.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new BadRequestException("Mall must be verified before publishing active mall-wide promotions");
        }

        Category category = null;
        if (request.getCategoryId() != null && !request.getCategoryId().isBlank()) {
            category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        }

        MallOffer mo = MallOffer.builder()
                .mallId(mall.getId())
                .mallName(mall.getName())
                .mallArea(mall.getArea())
                .mallCity(mall.getCity())
                .categoryId(category != null ? category.getId() : null)
                .categoryName(category != null ? category.getName() : null)
                .createdBy(currentUser.getId())
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .bannerLabel(request.getBannerLabel())
                .termsAndConditions(request.getTermsAndConditions())
                .imageUrl(UrlValidation.sanitizeMediaUrl(request.getImageUrl(), "imageUrl"))
                .startDate(request.getStartDate())
                .expiryDate(request.getExpiryDate())
                .status(status)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        mo = mallOfferRepository.save(mo);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "MALL_OFFER_CREATED", "MALL_OFFER", mo.getId(),
                Map.of("mallId", mallId));
        return toOfferResponse(mo);
    }

    public List<MallOfferResponse> listMallOffers(String mallId, SecurityUser viewer) {
        Mall mall = mallRepository.findById(mallId)
                .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
        boolean isManager = viewer != null && (viewer.getId().equals(mall.getAdminUserId()) || viewer.getRole() == UserRole.PLATFORM_ADMIN);
        Instant now = Instant.now();
        List<MallOffer> list = isManager
                ? mallOfferRepository.findByMallIdOrderByCreatedAtDesc(mallId)
                : (mall.getVerificationStatus() == VerificationStatus.VERIFIED
                ? mallOfferRepository.findByMallIdAndStatusAndStartDateLessThanEqualAndExpiryDateGreaterThanOrderByCreatedAtDesc(
                        mallId, OfferStatus.ACTIVE, now, now)
                : List.of());
        return list.stream().map(MallService::toOfferResponse).toList();
    }

    public void assertCanManageMall(Mall mall, SecurityUser user) {
        if (user.getRole() == UserRole.PLATFORM_ADMIN) return;
        if (!user.getId().equals(mall.getAdminUserId()) || user.getRole() != UserRole.MALL_ADMIN) {
            throw new ForbiddenException("You do not have permission to manage this mall");
        }
    }

    public MallResponse toResponse(Mall m) {
        return MallResponse.builder()
                .id(m.getId())
                .name(m.getName())
                .slug(m.getSlug())
                .description(m.getDescription())
                .address(m.getAddress())
                .area(m.getArea())
                .city(m.getCity())
                .state(m.getState())
                .pincode(m.getPincode())
                .latitude(m.getLatitude())
                .longitude(m.getLongitude())
                .logoUrl(m.getLogoUrl())
                .coverImageUrl(m.getCoverImageUrl())
                .openingHours(m.getOpeningHours())
                .contactPhone(m.getContactPhone())
                .adminUserId(m.getAdminUserId())
                .verificationStatus(m.getVerificationStatus())
                .rejectionReason(m.getRejectionReason())
                .storeCount(shopRepository.countByMallId(m.getId()))
                .activeMallOfferCount(mallOfferRepository.countByMallIdAndStatus(m.getId(), OfferStatus.ACTIVE))
                .createdAt(m.getCreatedAt())
                .build();
    }

    public static MallOfferResponse toOfferResponse(MallOffer mo) {
        return MallOfferResponse.builder()
                .id(mo.getId())
                .mallId(mo.getMallId())
                .mallName(mo.getMallName())
                .mallArea(mo.getMallArea())
                .mallCity(mo.getMallCity())
                .categoryId(mo.getCategoryId())
                .categoryName(mo.getCategoryName())
                .title(mo.getTitle())
                .description(mo.getDescription())
                .bannerLabel(mo.getBannerLabel())
                .termsAndConditions(mo.getTermsAndConditions())
                .imageUrl(mo.getImageUrl())
                .startDate(mo.getStartDate())
                .expiryDate(mo.getExpiryDate())
                .status(mo.getStatus())
                .viewCount(mo.getViewCount())
                .createdAt(mo.getCreatedAt())
                .build();
    }
}
