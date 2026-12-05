package com.offermap.admin;

import com.offermap.auth.AuthService;
import com.offermap.auth.SecurityUser;
import com.offermap.auth.dto.AuthDtos.UserProfileResponse;
import com.offermap.category.Category;
import com.offermap.category.CategoryRepository;
import com.offermap.common.AuditLog;
import com.offermap.common.AuditLogRepository;
import com.offermap.common.AuditService;
import com.offermap.common.PageResponse;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.mall.Mall;
import com.offermap.mall.MallRepository;
import com.offermap.mall.MallService;
import com.offermap.mall.dto.MallDtos.MallResponse;
import com.offermap.offer.ModerationStatus;
import com.offermap.offer.Offer;
import com.offermap.offer.OfferRepository;
import com.offermap.offer.OfferService;
import com.offermap.offer.OfferStatus;
import com.offermap.offer.dto.OfferDtos.OfferResponse;
import com.offermap.organization.Organization;
import com.offermap.organization.OrganizationRepository;
import com.offermap.organization.OrganizationService;
import com.offermap.organization.dto.OrganizationDtos.OrganizationResponse;
import com.offermap.shop.Shop;
import com.offermap.shop.ShopRepository;
import com.offermap.shop.ShopService;
import com.offermap.shop.VerificationStatus;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final OrganizationRepository organizationRepository;
    private final MallRepository mallRepository;
    private final OfferRepository offerRepository;
    private final CategoryRepository categoryRepository;
    private final ReportRepository reportRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuthService authService;
    private final OfferService offerService;
    private final MallService mallService;
    private final AuditService auditService;
    private final MongoTemplate mongoTemplate;

    public AdminDashboardResponse getDashboard() {
        long totalUsers = userRepository.count();
        long totalRetailers = userRepository.countByRole(UserRole.INDEPENDENT_RETAILER)
                + userRepository.countByRole(UserRole.ORGANIZATION_ADMIN)
                + userRepository.countByRole(UserRole.MALL_ADMIN);
        long verifiedShops = shopRepository.countByVerificationStatus(VerificationStatus.VERIFIED);
        long pendingShops = shopRepository.countByVerificationStatus(VerificationStatus.PENDING);
        long pendingOrgs = organizationRepository.countByVerificationStatus(VerificationStatus.PENDING);
        long pendingMalls = mallRepository.countByVerificationStatus(VerificationStatus.PENDING);
        long activeOffers = offerRepository.countByStatus(OfferStatus.ACTIVE);
        long openReports = reportRepository.countByStatus("OPEN");

        Aggregation totalViewsAgg = Aggregation.newAggregation(
                Aggregation.group().sum("viewCount").as("totalViews")
        );
        AggregationResults<Map> totalViewsRes = mongoTemplate.aggregate(totalViewsAgg, Offer.class, Map.class);
        long totalOfferViews = totalViewsRes.getUniqueMappedResult() != null
                ? ((Number) totalViewsRes.getUniqueMappedResult().get("totalViews")).longValue()
                : 0L;

        Aggregation catAgg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").is(OfferStatus.ACTIVE)),
                Aggregation.group("categoryId")
                        .count().as("activeOfferCount")
                        .sum("viewCount").as("totalViews")
        );
        AggregationResults<Map> catAggRes = mongoTemplate.aggregate(catAgg, Offer.class, Map.class);
        Map<String, Map> statsByCatId = catAggRes.getMappedResults().stream()
                .filter(m -> m.get("_id") != null)
                .collect(Collectors.toMap(m -> m.get("_id").toString(), m -> m));

        List<CategoryStatItem> categoryStats = categoryRepository.findAllByOrderByDisplayOrderAscNameAsc()
                .stream()
                .map(c -> {
                    Map agg = statsByCatId.get(c.getId());
                    long count = agg != null ? ((Number) agg.get("activeOfferCount")).longValue() : 0L;
                    long views = agg != null ? ((Number) agg.get("totalViews")).longValue() : 0L;
                    return CategoryStatItem.builder()
                            .categoryName(c.getName())
                            .activeOfferCount(count)
                            .totalViews(views)
                            .build();
                })
                .sorted(Comparator.comparingLong(CategoryStatItem::getActiveOfferCount).reversed()
                        .thenComparing(CategoryStatItem::getCategoryName))
                .toList();

        return AdminDashboardResponse.builder()
                .totalUsers(totalUsers)
                .totalRetailers(totalRetailers)
                .verifiedShops(verifiedShops)
                .pendingVerifications(pendingShops + pendingOrgs + pendingMalls)
                .totalActiveOffers(activeOffers)
                .totalOfferViews(totalOfferViews)
                .openReports(openReports)
                .categoryStats(categoryStats)
                .build();
    }

    public PendingVerificationsResponse getPendingVerifications() {
        List<ShopResponse> shops = shopRepository
                .findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus.PENDING, PageRequest.of(0, 50))
                .getContent().stream().map(ShopService::toResponse).toList();
        List<OrganizationResponse> orgs = organizationRepository
                .findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus.PENDING, PageRequest.of(0, 50))
                .getContent().stream()
                .map(o -> OrganizationService.toResponse(o, shopRepository.countByOrganizationId(o.getId())))
                .toList();
        List<MallResponse> malls = mallRepository
                .findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus.PENDING, PageRequest.of(0, 50))
                .getContent().stream().map(mallService::toResponse).toList();

        return PendingVerificationsResponse.builder()
                .shops(shops)
                .organizations(orgs)
                .malls(malls)
                .build();
    }

    public ShopResponse verifyShop(String shopId, SecurityUser admin, VerificationStatus status, String reason) {
        Shop shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));

        shop.setVerificationStatus(status);
        shop.setVerifiedBy(admin.getId());
        shop.setVerifiedAt(Instant.now());
        shop.setRejectionReason(status == VerificationStatus.REJECTED || status == VerificationStatus.SUSPENDED ? reason : null);
        shop.setUpdatedAt(Instant.now());
        shop = shopRepository.save(shop);

        auditService.log(admin.getId(), admin.getEmail(), "SHOP_VERIFICATION_" + status.name(), "SHOP", shopId,
                Map.of("reason", reason == null ? "" : reason));
        return ShopService.toResponse(shop);
    }

    public OrganizationResponse verifyOrganization(String orgId, SecurityUser admin, VerificationStatus status, String reason) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));

        org.setVerificationStatus(status);
        org.setVerifiedBy(admin.getId());
        org.setVerifiedAt(Instant.now());
        org.setRejectionReason(status == VerificationStatus.REJECTED || status == VerificationStatus.SUSPENDED ? reason : null);
        org.setUpdatedAt(Instant.now());
        org = organizationRepository.save(org);

        auditService.log(admin.getId(), admin.getEmail(), "ORG_VERIFICATION_" + status.name(), "ORGANIZATION", orgId,
                Map.of("reason", reason == null ? "" : reason));
        return OrganizationService.toResponse(org, shopRepository.countByOrganizationId(orgId));
    }

    public MallResponse verifyMall(String mallId, SecurityUser admin, VerificationStatus status, String reason) {
        Mall mall = mallRepository.findById(mallId)
                .orElseThrow(() -> new ResourceNotFoundException("Mall not found"));

        mall.setVerificationStatus(status);
        mall.setVerifiedBy(admin.getId());
        mall.setVerifiedAt(Instant.now());
        mall.setRejectionReason(status == VerificationStatus.REJECTED || status == VerificationStatus.SUSPENDED ? reason : null);
        mall.setUpdatedAt(Instant.now());
        mall = mallRepository.save(mall);

        auditService.log(admin.getId(), admin.getEmail(), "MALL_VERIFICATION_" + status.name(), "MALL", mallId,
                Map.of("reason", reason == null ? "" : reason));
        return mallService.toResponse(mall);
    }

    public PageResponse<OfferResponse> listOffersForModeration(int page, int size) {
        Page<Offer> offers = offerRepository.findAll(PageRequest.of(page, size));
        List<OfferResponse> enriched = offerService.enrichList(offers.getContent(), java.util.Set.of());
        return PageResponse.<OfferResponse>builder()
                .content(enriched)
                .page(offers.getNumber())
                .size(offers.getSize())
                .totalElements(offers.getTotalElements())
                .totalPages(offers.getTotalPages())
                .last(offers.isLast())
                .build();
    }

    public OfferResponse moderateOffer(String offerId, SecurityUser admin, ModerationStatus moderationStatus, String note) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));

        offer.setModerationStatus(moderationStatus);
        offer.setModerationNote(note);
        offer.setModeratedBy(admin.getId());
        if (moderationStatus == ModerationStatus.REJECTED) {
            offer.setStatus(OfferStatus.REJECTED);
        }
        offer.setUpdatedAt(Instant.now());
        offer = offerRepository.save(offer);

        auditService.log(admin.getId(), admin.getEmail(), "OFFER_MODERATED_" + moderationStatus.name(), "OFFER", offerId,
                Map.of("note", note == null ? "" : note));
        return offerService.enrichResponse(offer, false, null);
    }

    public PageResponse<UserProfileResponse> listUsers(int page, int size) {
        return PageResponse.from(userRepository.findAll(PageRequest.of(page, size)).map(AuthService::toProfile));
    }

    public UserProfileResponse updateUserStatus(String userId, SecurityUser admin, AccountStatus status) {
        if (userId.equals(admin.getId())) {
            throw new BadRequestException("Administrators cannot suspend their own account");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setStatus(status);
        user.setUpdatedAt(Instant.now());
        user = userRepository.save(user);
        if (status == AccountStatus.SUSPENDED) {
            authService.revokeAllForUser(user.getId());
        }
        auditService.log(admin.getId(), admin.getEmail(), "USER_STATUS_" + status.name(), "USER", userId, Map.of());
        return AuthService.toProfile(user);
    }

    public PageResponse<ReportController.ReportResponse> listReports(int page, int size) {
        return PageResponse.from(reportRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))
                .map(ReportController::toResponse));
    }

    public ReportController.ReportResponse resolveReport(String reportId, SecurityUser admin, String status, String note) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));
        report.setStatus(status);
        report.setResolutionNote(note);
        report.setResolvedBy(admin.getId());
        report.setResolvedAt(Instant.now());
        report.setUpdatedAt(Instant.now());
        report = reportRepository.save(report);
        auditService.log(admin.getId(), admin.getEmail(), "REPORT_UPDATED_" + status, "REPORT", reportId,
                Map.of("note", note == null ? "" : note));
        return ReportController.toResponse(report);
    }

    public PageResponse<AuditLogResponse> listAuditLogs(int page, int size) {
        int clampedSize = Math.min(Math.max(1, size), 100);
        return PageResponse.from(
                auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(0, page), clampedSize))
                        .map(entry -> AuditLogResponse.builder()
                                .id(entry.getId())
                                .actorId(entry.getActorId())
                                .actorEmail(entry.getActorEmail())
                                .action(entry.getAction())
                                .entityType(entry.getEntityType())
                                .entityId(entry.getEntityId())
                                .details(entry.getDetails())
                                .createdAt(entry.getCreatedAt())
                                .build())
        );
    }

    @Data
    @Builder
    public static class AuditLogResponse {
        private String id;
        private String actorId;
        private String actorEmail;
        private String action;
        private String entityType;
        private String entityId;
        private Map<String, Object> details;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class CategoryStatItem {
        private String categoryName;
        private long activeOfferCount;
        private long totalViews;
    }

    @Data
    @Builder
    public static class AdminDashboardResponse {
        private long totalUsers;
        private long totalRetailers;
        private long verifiedShops;
        private long pendingVerifications;
        private long totalActiveOffers;
        private long totalOfferViews;
        private long openReports;
        private List<CategoryStatItem> categoryStats;
    }

    @Data
    @Builder
    public static class PendingVerificationsResponse {
        private List<ShopResponse> shops;
        private List<OrganizationResponse> organizations;
        private List<MallResponse> malls;
    }
}
