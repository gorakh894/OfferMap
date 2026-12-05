package com.offermap.offer;

import com.mongodb.client.result.UpdateResult;
import com.offermap.auth.SecurityUser;
import com.offermap.category.Category;
import com.offermap.category.CategoryRepository;
import com.offermap.common.AuditService;
import com.offermap.common.PageResponse;
import com.offermap.common.UrlValidation;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.favorite.Favorite;
import com.offermap.favorite.FavoriteRepository;
import com.offermap.offer.dto.OfferDtos.*;
import com.offermap.shop.*;
import com.offermap.user.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfferService {

    private final OfferRepository offerRepository;
    private final NearbyOfferRepository nearbyOfferRepository;
    private final OfferViewRepository offerViewRepository;
    private final ShopRepository shopRepository;
    private final ShopStaffRepository shopStaffRepository;
    private final CategoryRepository categoryRepository;
    private final FavoriteRepository favoriteRepository;
    private final ShopService shopService;
    private final AuditService auditService;
    private final MongoTemplate mongoTemplate;

    public OfferResponse createOffer(String shopId, SecurityUser currentUser, OfferRequest request) {
        Shop shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop or branch not found"));

        shopService.assertCanPublishOffersForShop(shop, currentUser);
        validateOfferDatesAndDiscount(request);

        OfferStatus requestedStatus = request.getStatus() != null ? request.getStatus() : OfferStatus.ACTIVE;
        if (requestedStatus == OfferStatus.EXPIRED || requestedStatus == OfferStatus.REJECTED) {
            throw new BadRequestException("Cannot create an offer with status " + requestedStatus);
        }
        if (requestedStatus == OfferStatus.ACTIVE && shop.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new BadRequestException("Shop must be verified before publishing active offers. Save as DRAFT until verified.");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Offer offer = Offer.builder()
                .shopId(shop.getId())
                .categoryId(category.getId())
                .createdBy(currentUser.getId())
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .discountLabel(resolveDiscountLabel(request))
                .termsAndConditions(request.getTermsAndConditions())
                .promoCode(request.getPromoCode())
                .imageUrl(UrlValidation.sanitizeMediaUrl(request.getImageUrl(), "imageUrl"))
                .startDate(request.getStartDate())
                .expiryDate(request.getExpiryDate())
                .status(requestedStatus)
                .moderationStatus(ModerationStatus.APPROVED)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        offer = offerRepository.save(offer);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "OFFER_CREATED", "OFFER", offer.getId(),
                Map.of("shopId", shopId, "status", offer.getStatus().name()));
        return toResponse(offer, shop, category, false, null);
    }

    public OfferResponse updateOffer(String offerId, SecurityUser currentUser, OfferRequest request) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        Shop shop = shopRepository.findById(offer.getShopId())
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));
        shopService.assertCanPublishOffersForShop(shop, currentUser);
        validateOfferDatesAndDiscount(request);

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        offer.setTitle(request.getTitle().trim());
        offer.setDescription(request.getDescription().trim());
        offer.setCategoryId(category.getId());
        offer.setDiscountType(request.getDiscountType());
        offer.setDiscountValue(request.getDiscountValue());
        offer.setDiscountLabel(resolveDiscountLabel(request));
        offer.setTermsAndConditions(request.getTermsAndConditions());
        offer.setPromoCode(request.getPromoCode());
        offer.setImageUrl(UrlValidation.sanitizeMediaUrl(request.getImageUrl(), "imageUrl"));
        offer.setStartDate(request.getStartDate());
        offer.setExpiryDate(request.getExpiryDate());
        offer.setUpdatedAt(Instant.now());

        if (request.getStatus() != null) {
            if (request.getStatus() == OfferStatus.ACTIVE && shop.getVerificationStatus() != VerificationStatus.VERIFIED) {
                throw new BadRequestException("Shop must be verified before activating an offer");
            }
            if (request.getStatus() == OfferStatus.DRAFT || request.getStatus() == OfferStatus.ACTIVE || request.getStatus() == OfferStatus.PAUSED) {
                offer.setStatus(request.getStatus());
            }
        }

        offer = offerRepository.save(offer);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "OFFER_UPDATED", "OFFER", offer.getId(), Map.of());
        return toResponse(offer, shop, category, false, null);
    }

    public OfferResponse updateStatus(String offerId, SecurityUser currentUser, OfferStatus newStatus) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        Shop shop = shopRepository.findById(offer.getShopId())
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));
        shopService.assertCanPublishOffersForShop(shop, currentUser);

        if (newStatus != OfferStatus.ACTIVE && newStatus != OfferStatus.PAUSED && newStatus != OfferStatus.DRAFT) {
            throw new BadRequestException("Invalid status transition to " + newStatus);
        }
        if (newStatus == OfferStatus.ACTIVE) {
            if (shop.getVerificationStatus() != VerificationStatus.VERIFIED) {
                throw new BadRequestException("Shop must be verified before activating an offer");
            }
            if (offer.getExpiryDate().isBefore(Instant.now())) {
                throw new BadRequestException("Cannot activate an expired offer. Extend the expiry date first.");
            }
            if (offer.getModerationStatus() == ModerationStatus.REJECTED) {
                throw new BadRequestException("Rejected offer cannot be activated");
            }
        }

        offer.setStatus(newStatus);
        offer.setUpdatedAt(Instant.now());
        offer = offerRepository.save(offer);
        auditService.log(currentUser.getId(), currentUser.getEmail(), "OFFER_STATUS_CHANGED", "OFFER", offerId,
                Map.of("status", newStatus.name()));
        return enrichResponse(offer, false, null);
    }

    public List<OfferResponse> listOffersForShop(String shopId, SecurityUser viewer) {
        Shop shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));

        boolean isManagerOrOwner = viewer != null && shopService.canViewUnverifiedShop(shop, viewer);
        if (isManagerOrOwner) {
            return enrichList(offerRepository.findByShopIdOrderByCreatedAtDesc(shopId), Set.of());
        }
        if (shop.getVerificationStatus() != VerificationStatus.VERIFIED || !shop.isActive()) {
            return List.of();
        }
        Instant now = Instant.now();
        Set<String> favIds = getFavoriteIds(viewer);
        return enrichList(
                offerRepository.findByShopIdAndStatusAndModerationStatusAndStartDateLessThanEqualAndExpiryDateGreaterThanOrderByCreatedAtDesc(
                        shopId, OfferStatus.ACTIVE, ModerationStatus.APPROVED, now, now
                ),
                favIds
        );
    }

    public List<OfferResponse> getMyOffers(SecurityUser currentUser) {
        List<Shop> shops;
        if (currentUser.getRole() == UserRole.BRANCH_MANAGER) {
            List<String> ids = shopStaffRepository.findByUserIdAndStatus(currentUser.getId(), MemberStatus.ACTIVE)
                    .stream().map(ShopStaff::getShopId).toList();
            shops = shopRepository.findAllById(ids);
        } else {
            shops = shopRepository.findByOwnerIdOrderByCreatedAtDesc(currentUser.getId());
        }
        List<String> shopIds = shops.stream().map(Shop::getId).toList();
        if (shopIds.isEmpty()) return List.of();
        return enrichList(offerRepository.findByShopIdInOrderByCreatedAtDesc(shopIds), Set.of());
    }

    public PageResponse<OfferResponse> getNearbyOffers(
            double latitude,
            double longitude,
            double radiusKm,
            String categorySlug,
            DiscountType discountType,
            String q,
            String city,
            String area,
            String sortBy,
            int page,
            int size,
            SecurityUser viewer
    ) {
        return nearbyOfferRepository.findNearbyOffers(
                latitude, longitude, radiusKm, categorySlug, discountType, q, city, area, sortBy,
                Math.max(0, page), Math.min(Math.max(1, size), 50), getFavoriteIds(viewer)
        );
    }

    public PageResponse<OfferResponse> searchOffers(
            String city,
            String area,
            String categorySlug,
            DiscountType discountType,
            String q,
            String sortBy,
            int page,
            int size,
            SecurityUser viewer
    ) {
        return nearbyOfferRepository.searchPublicOffers(
                city, area, categorySlug, discountType, q, sortBy,
                Math.max(0, page), Math.min(Math.max(1, size), 50), getFavoriteIds(viewer)
        );
    }

    public List<OfferResponse> getFeaturedOffers(SecurityUser viewer) {
        Instant now = Instant.now();
        Set<String> favIds = getFavoriteIds(viewer);
        List<Offer> featured = offerRepository
                .findByFeaturedTrueAndStatusAndModerationStatusAndStartDateLessThanEqualAndExpiryDateGreaterThanOrderByViewCountDescCreatedAtDesc(
                        OfferStatus.ACTIVE, ModerationStatus.APPROVED, now, now, PageRequest.of(0, 8)
                );
        return enrichList(featured, favIds).stream()
                .filter(OfferResponse::isShopVerified)
                .toList();
    }

    public OfferResponse getOffer(String id, SecurityUser viewer) {
        Offer offer = offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        Shop shop = shopRepository.findById(offer.getShopId())
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));

        boolean isPrivileged = viewer != null && shopService.canViewUnverifiedShop(shop, viewer);
        if (!isPrivileged && !isPubliclyVisible(offer, shop)) {
            throw new ResourceNotFoundException("Offer is not currently available");
        }
        boolean fav = viewer != null && favoriteRepository.existsByUserIdAndOfferId(viewer.getId(), id);
        Category category = categoryRepository.findById(offer.getCategoryId()).orElse(null);
        return toResponse(offer, shop, category, fav, null);
    }

    public void trackEvent(String offerId, OfferViewEventType eventType, SecurityUser viewer) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        Shop shop = shopRepository.findById(offer.getShopId())
                .orElseThrow(() -> new ResourceNotFoundException("Offer is not currently available"));
        if (!isPubliclyVisible(offer, shop)) {
            throw new ResourceNotFoundException("Offer is not currently available");
        }

        Instant now = Instant.now();
        OfferView view = OfferView.builder()
                .offerId(offer.getId())
                .userId(viewer != null ? viewer.getId() : null)
                .eventType(eventType)
                .createdAt(now)
                .build();
        offerViewRepository.save(view);

        Update update = new Update().set("updatedAt", now);
        if (eventType == OfferViewEventType.VIEW) {
            update.inc("viewCount", 1);
        } else if (eventType == OfferViewEventType.DIRECTIONS_CLICK) {
            update.inc("directionsClickCount", 1);
        }
        mongoTemplate.updateFirst(Query.query(Criteria.where("_id").is(offer.getId())), update, Offer.class);
    }

    @Scheduled(fixedDelay = 300_000)
    public void expireElapsedOffers() {
        Instant now = Instant.now();
        Query query = Query.query(Criteria.where("expiryDate").lte(now)
                .and("status").in(OfferStatus.ACTIVE, OfferStatus.PAUSED));
        Update update = new Update()
                .set("status", OfferStatus.EXPIRED)
                .set("updatedAt", now);
        UpdateResult result = mongoTemplate.updateMulti(query, update, Offer.class);
        if (result.getModifiedCount() > 0) {
            log.info("Marked {} elapsed offers as EXPIRED", result.getModifiedCount());
        }
    }

    public boolean isPubliclyVisible(Offer offer, Shop shop) {
        Instant now = Instant.now();
        return offer.getStatus() == OfferStatus.ACTIVE
                && offer.getModerationStatus() == ModerationStatus.APPROVED
                && shop.getVerificationStatus() == VerificationStatus.VERIFIED
                && shop.isActive()
                && !offer.getStartDate().isAfter(now)
                && offer.getExpiryDate().isAfter(now);
    }

    public OfferResponse enrichResponse(Offer offer, boolean favorited, Double distanceKm) {
        Shop shop = shopRepository.findById(offer.getShopId()).orElse(null);
        Category cat = categoryRepository.findById(offer.getCategoryId()).orElse(null);
        return toResponse(offer, shop, cat, favorited, distanceKm);
    }

    public List<OfferResponse> enrichList(List<Offer> offers, Set<String> favIds) {
        if (offers.isEmpty()) return List.of();
        Set<String> shopIds = offers.stream().map(Offer::getShopId).collect(Collectors.toSet());
        Map<String, Shop> shopMap = shopRepository.findAllById(shopIds).stream()
                .collect(Collectors.toMap(Shop::getId, s -> s));
        Map<String, Category> catMap = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, c -> c));
        return offers.stream()
                .map(o -> toResponse(o, shopMap.get(o.getShopId()), catMap.get(o.getCategoryId()),
                        favIds.contains(o.getId()), null))
                .toList();
    }

    private void validateOfferDatesAndDiscount(OfferRequest request) {
        if (!request.getExpiryDate().isAfter(request.getStartDate())) {
            throw new BadRequestException("Expiry date must be after start date");
        }
        if (request.getDiscountType() == DiscountType.PERCENTAGE) {
            if (request.getDiscountValue() == null
                    || request.getDiscountValue().doubleValue() <= 0
                    || request.getDiscountValue().doubleValue() > 100) {
                throw new BadRequestException("Percentage discount must be between 1 and 100");
            }
        }
        if (request.getDiscountType() == DiscountType.FIXED_AMOUNT) {
            if (request.getDiscountValue() == null || request.getDiscountValue().doubleValue() <= 0) {
                throw new BadRequestException("Fixed amount discount must be greater than 0");
            }
        }
    }

    private String resolveDiscountLabel(OfferRequest req) {
        if (req.getDiscountLabel() != null && !req.getDiscountLabel().isBlank()) {
            return req.getDiscountLabel().trim();
        }
        return switch (req.getDiscountType()) {
            case PERCENTAGE -> req.getDiscountValue().stripTrailingZeros().toPlainString() + "% OFF";
            case FIXED_AMOUNT -> "Flat ₹" + req.getDiscountValue().stripTrailingZeros().toPlainString() + " OFF";
            case BOGO -> "Buy 1 Get 1";
            case SPECIAL_PROMOTION -> "Special Offer";
        };
    }

    private Set<String> getFavoriteIds(SecurityUser viewer) {
        if (viewer == null) return Set.of();
        return favoriteRepository.findByUserIdOrderByCreatedAtDesc(viewer.getId())
                .stream()
                .map(Favorite::getOfferId)
                .collect(Collectors.toSet());
    }

    public static OfferResponse toResponse(Offer offer, Shop s, Category c, boolean favorited, Double distanceKm) {
        return OfferResponse.builder()
                .id(offer.getId())
                .shopId(offer.getShopId())
                .shopName(s != null ? s.getName() : "Unknown Shop")
                .shopSlug(s != null ? s.getSlug() : "")
                .shopArea(s != null ? s.getArea() : "")
                .shopCity(s != null ? s.getCity() : "")
                .shopAddress(s != null ? s.getAddress() : "")
                .shopLatitude(s != null ? s.getLatitude() : 0.0)
                .shopLongitude(s != null ? s.getLongitude() : 0.0)
                .shopLogoUrl(s != null ? s.getLogoUrl() : null)
                .shopVerified(s != null && s.getVerificationStatus() == VerificationStatus.VERIFIED && s.isActive())
                .mallId(s != null ? s.getMallId() : null)
                .mallName(s != null ? s.getMallName() : null)
                .categoryId(offer.getCategoryId())
                .categoryName(c != null ? c.getName() : "General")
                .categorySlug(c != null ? c.getSlug() : "general")
                .title(offer.getTitle())
                .description(offer.getDescription())
                .discountType(offer.getDiscountType())
                .discountValue(offer.getDiscountValue())
                .discountLabel(offer.getDiscountLabel())
                .termsAndConditions(offer.getTermsAndConditions())
                .promoCode(offer.getPromoCode())
                .imageUrl(offer.getImageUrl())
                .startDate(offer.getStartDate())
                .expiryDate(offer.getExpiryDate())
                .status(offer.getStatus())
                .moderationStatus(offer.getModerationStatus())
                .moderationNote(offer.getModerationNote())
                .featured(offer.isFeatured())
                .viewCount(offer.getViewCount())
                .directionsClickCount(offer.getDirectionsClickCount())
                .distanceKm(distanceKm)
                .favorited(favorited)
                .createdAt(offer.getCreatedAt())
                .build();
    }
}
