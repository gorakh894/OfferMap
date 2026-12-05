package com.offermap.analytics;

import com.offermap.auth.SecurityUser;
import com.offermap.exception.ForbiddenException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.mall.Mall;
import com.offermap.mall.MallOffer;
import com.offermap.mall.MallOfferRepository;
import com.offermap.mall.MallRepository;
import com.offermap.offer.Offer;
import com.offermap.offer.OfferRepository;
import com.offermap.offer.OfferStatus;
import com.offermap.organization.Organization;
import com.offermap.organization.OrganizationRepository;
import com.offermap.organization.OrganizationService;
import com.offermap.shop.*;
import com.offermap.user.UserRole;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final ShopRepository shopRepository;
    private final ShopStaffRepository shopStaffRepository;
    private final OfferRepository offerRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationService organizationService;
    private final MallRepository mallRepository;
    private final MallOfferRepository mallOfferRepository;

    public RetailerAnalyticsResponse getRetailerOrBranchAnalytics(SecurityUser currentUser) {
        List<Shop> shops;
        if (currentUser.getRole() == UserRole.BRANCH_MANAGER) {
            List<String> ids = shopStaffRepository.findByUserIdAndStatus(currentUser.getId(), MemberStatus.ACTIVE)
                    .stream().map(ShopStaff::getShopId).toList();
            shops = shopRepository.findAllById(ids);
        } else {
            shops = shopRepository.findByOwnerIdOrderByCreatedAtDesc(currentUser.getId());
        }

        Map<String, String> shopNames = shops.stream()
                .collect(Collectors.toMap(Shop::getId, Shop::getName, (a, b) -> a));
        List<String> shopIds = shops.stream().map(Shop::getId).toList();
        List<Offer> allOffers = shopIds.isEmpty() ? List.of() : offerRepository.findByShopIdInOrderByCreatedAtDesc(shopIds);

        long totalViews = allOffers.stream().mapToLong(Offer::getViewCount).sum();
        long totalDirectionsClicks = allOffers.stream().mapToLong(Offer::getDirectionsClickCount).sum();
        long activeOffers = allOffers.stream().filter(o -> o.getStatus() == OfferStatus.ACTIVE).count();
        long expiredOffers = allOffers.stream().filter(o -> o.getStatus() == OfferStatus.EXPIRED).count();

        List<OfferPerformanceItem> perOffer = allOffers.stream()
                .sorted(Comparator.comparingLong(Offer::getViewCount).reversed())
                .map(o -> OfferPerformanceItem.builder()
                        .offerId(o.getId())
                        .title(o.getTitle())
                        .shopName(shopNames.getOrDefault(o.getShopId(), "Shop"))
                        .status(o.getStatus().name())
                        .views(o.getViewCount())
                        .directionsClicks(o.getDirectionsClickCount())
                        .build())
                .toList();

        return RetailerAnalyticsResponse.builder()
                .totalShops(shops.size())
                .totalOffers(allOffers.size())
                .activeOffers(activeOffers)
                .expiredOffers(expiredOffers)
                .totalOfferViews(totalViews)
                .totalDirectionsClicks(totalDirectionsClicks)
                .topViewedOffers(perOffer.stream().limit(5).toList())
                .offersBreakdown(perOffer)
                .disclaimer("Views and directions clicks represent customer interest metrics, not confirmed sales or redemptions.")
                .build();
    }

    public OrganizationAnalyticsResponse getOrganizationAnalytics(String orgId, SecurityUser currentUser) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        organizationService.assertCanAccessOrganization(org, currentUser);

        List<Shop> branches = shopRepository.findByOrganizationIdOrderByCreatedAtDesc(orgId);
        long activeBranches = branches.stream()
                .filter(b -> b.isActive() && b.getVerificationStatus() == VerificationStatus.VERIFIED)
                .count();

        List<String> branchIds = branches.stream().map(Shop::getId).toList();
        Map<String, List<Offer>> offersByBranch = branchIds.isEmpty()
                ? Map.of()
                : offerRepository.findByShopIdInOrderByCreatedAtDesc(branchIds).stream()
                .collect(Collectors.groupingBy(Offer::getShopId));

        List<BranchPerformanceItem> branchPerf = branches.stream().map(b -> {
            List<Offer> offers = offersByBranch.getOrDefault(b.getId(), List.of());
            long active = offers.stream().filter(o -> o.getStatus() == OfferStatus.ACTIVE).count();
            long views = offers.stream().mapToLong(Offer::getViewCount).sum();
            long dirClicks = offers.stream().mapToLong(Offer::getDirectionsClickCount).sum();
            return BranchPerformanceItem.builder()
                    .branchId(b.getId())
                    .branchName(b.getName())
                    .area(b.getArea())
                    .verificationStatus(b.getVerificationStatus().name())
                    .totalOffers(offers.size())
                    .activeOffers(active)
                    .totalViews(views)
                    .directionsClicks(dirClicks)
                    .build();
        }).toList();

        long totalOffers = branchPerf.stream().mapToLong(BranchPerformanceItem::getTotalOffers).sum();
        long totalViews = branchPerf.stream().mapToLong(BranchPerformanceItem::getTotalViews).sum();
        long totalClicks = branchPerf.stream().mapToLong(BranchPerformanceItem::getDirectionsClicks).sum();

        return OrganizationAnalyticsResponse.builder()
                .organizationId(org.getId())
                .organizationName(org.getName())
                .totalBranches(branches.size())
                .activeBranches(activeBranches)
                .totalOffers(totalOffers)
                .totalViews(totalViews)
                .totalDirectionsClicks(totalClicks)
                .branchPerformance(branchPerf)
                .build();
    }

    public MallAnalyticsResponse getMallAnalytics(String mallId, SecurityUser currentUser) {
        Mall mall = mallRepository.findById(mallId)
                .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));
        if (!currentUser.getId().equals(mall.getAdminUserId()) && currentUser.getRole() != UserRole.PLATFORM_ADMIN) {
            throw new ForbiddenException("You do not have permission to view analytics for this mall");
        }
        List<Shop> stores = shopRepository.findByMallIdOrderByCreatedAtDesc(mallId);
        List<MallOffer> mallOffers = mallOfferRepository.findByMallIdOrderByCreatedAtDesc(mallId);
        List<String> storeIds = stores.stream().map(Shop::getId).toList();
        List<Offer> storeOffersList = storeIds.isEmpty() ? List.of() : offerRepository.findByShopIdInOrderByCreatedAtDesc(storeIds);

        return MallAnalyticsResponse.builder()
                .mallId(mall.getId())
                .mallName(mall.getName())
                .totalStores(stores.size())
                .totalMallPromotions(mallOffers.size())
                .activeMallPromotions(mallOffers.stream().filter(mo -> mo.getStatus() == OfferStatus.ACTIVE).count())
                .totalMallPromotionViews(mallOffers.stream().mapToLong(MallOffer::getViewCount).sum())
                .totalStoreOffers(storeOffersList.size())
                .totalStoreOfferViews(storeOffersList.stream().mapToLong(Offer::getViewCount).sum())
                .build();
    }

    @Data
    @Builder
    public static class OfferPerformanceItem {
        private String offerId;
        private String title;
        private String shopName;
        private String status;
        private long views;
        private long directionsClicks;
    }

    @Data
    @Builder
    public static class RetailerAnalyticsResponse {
        private long totalShops;
        private long totalOffers;
        private long activeOffers;
        private long expiredOffers;
        private long totalOfferViews;
        private long totalDirectionsClicks;
        private List<OfferPerformanceItem> topViewedOffers;
        private List<OfferPerformanceItem> offersBreakdown;
        private String disclaimer;
    }

    @Data
    @Builder
    public static class BranchPerformanceItem {
        private String branchId;
        private String branchName;
        private String area;
        private String verificationStatus;
        private long totalOffers;
        private long activeOffers;
        private long totalViews;
        private long directionsClicks;
    }

    @Data
    @Builder
    public static class OrganizationAnalyticsResponse {
        private String organizationId;
        private String organizationName;
        private long totalBranches;
        private long activeBranches;
        private long totalOffers;
        private long totalViews;
        private long totalDirectionsClicks;
        private List<BranchPerformanceItem> branchPerformance;
    }

    @Data
    @Builder
    public static class MallAnalyticsResponse {
        private String mallId;
        private String mallName;
        private long totalStores;
        private long totalMallPromotions;
        private long activeMallPromotions;
        private long totalMallPromotionViews;
        private long totalStoreOffers;
        private long totalStoreOfferViews;
    }
}
