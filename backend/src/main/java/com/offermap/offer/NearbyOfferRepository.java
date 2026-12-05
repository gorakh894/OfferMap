package com.offermap.offer;

import com.offermap.category.Category;
import com.offermap.category.CategoryRepository;
import com.offermap.common.PageResponse;
import com.offermap.offer.dto.OfferDtos.OfferResponse;
import com.offermap.shop.Shop;
import com.offermap.shop.ShopService;
import com.offermap.shop.VerificationStatus;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.NearQuery;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class NearbyOfferRepository {

    private final MongoTemplate mongoTemplate;
    private final CategoryRepository categoryRepository;

    public PageResponse<ShopResponse> findNearbyShops(
            double latitude,
            double longitude,
            double radiusKm,
            String city,
            String area,
            int page,
            int size
    ) {
        double clampedRadius = Math.max(0.5, Math.min(radiusKm, 100.0));
        Criteria shopCriteria = buildVerifiedActiveShopCriteria(city, area);

        // MongoDB GeoJson / Point expects (longitude, latitude)
        NearQuery nearQuery = NearQuery.near(new Point(longitude, latitude), Metrics.KILOMETERS)
                .maxDistance(new Distance(clampedRadius, Metrics.KILOMETERS))
                .spherical(true)
                .limit(500)
                .query(Query.query(shopCriteria));

        GeoResults<Shop> results = mongoTemplate.geoNear(nearQuery, Shop.class);
        List<GeoResult<Shop>> all = results.getContent();

        long total = all.size();
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());

        List<ShopResponse> pageItems = all.subList(from, to).stream()
                .map(gr -> {
                    ShopResponse r = ShopService.toResponse(gr.getContent());
                    r.setDistanceKm(roundKm(gr.getDistance().getValue()));
                    return r;
                })
                .toList();

        int totalPages = size > 0 ? (int) Math.ceil((double) total / size) : 0;
        return PageResponse.<ShopResponse>builder()
                .content(pageItems)
                .page(page)
                .size(size)
                .totalElements(total)
                .totalPages(totalPages)
                .last(page + 1 >= totalPages)
                .build();
    }

    public PageResponse<OfferResponse> findNearbyOffers(
            double latitude,
            double longitude,
            double radiusKm,
            String categorySlug,
            DiscountType discountType,
            String searchQuery,
            String city,
            String area,
            String sortBy,
            int page,
            int size,
            Set<String> favoritedOfferIds
    ) {
        double clampedRadius = Math.max(0.5, Math.min(radiusKm, 100.0));
        Criteria shopCriteria = buildVerifiedActiveShopCriteria(city, area);

        NearQuery nearQuery = NearQuery.near(new Point(longitude, latitude), Metrics.KILOMETERS)
                .maxDistance(new Distance(clampedRadius, Metrics.KILOMETERS))
                .spherical(true)
                .limit(500)
                .query(Query.query(shopCriteria));

        GeoResults<Shop> geoResults = mongoTemplate.geoNear(nearQuery, Shop.class);
        if (geoResults.getContent().isEmpty()) {
            return emptyPage(page, size);
        }

        Map<String, Shop> shopMap = new LinkedHashMap<>();
        Map<String, Double> distanceMap = new HashMap<>();
        for (GeoResult<Shop> gr : geoResults.getContent()) {
            Shop s = gr.getContent();
            shopMap.put(s.getId(), s);
            distanceMap.put(s.getId(), roundKm(gr.getDistance().getValue()));
        }

        Criteria offerCriteria = buildActiveOfferCriteria(
                shopMap.keySet(), categorySlug, discountType, searchQuery, shopMap.values()
        );
        if (offerCriteria == null) {
            return emptyPage(page, size);
        }

        if ("latest".equalsIgnoreCase(sortBy)) {
            Query countQuery = Query.query(offerCriteria);
            long total = mongoTemplate.count(countQuery, Offer.class);
            Query pagedQuery = Query.query(offerCriteria)
                    .with(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
            List<Offer> offers = mongoTemplate.find(pagedQuery, Offer.class);
            return buildOfferPage(offers, total, page, size, shopMap, distanceMap, favoritedOfferIds);
        }

        List<Offer> matching = new ArrayList<>(mongoTemplate.find(Query.query(offerCriteria), Offer.class));
        matching.sort(Comparator
                .comparing((Offer o) -> distanceMap.getOrDefault(o.getShopId(), Double.MAX_VALUE))
                .thenComparing(Offer::getCreatedAt, Comparator.reverseOrder()));

        long total = matching.size();
        int from = Math.min(page * size, matching.size());
        int to = Math.min(from + size, matching.size());
        List<Offer> slice = matching.subList(from, to);

        return buildOfferPage(slice, total, page, size, shopMap, distanceMap, favoritedOfferIds);
    }

    public PageResponse<OfferResponse> searchPublicOffers(
            String city,
            String area,
            String categorySlug,
            DiscountType discountType,
            String searchQuery,
            String sortBy,
            int page,
            int size,
            Set<String> favoritedOfferIds
    ) {
        Criteria shopCriteria = buildVerifiedActiveShopCriteria(city, area);
        List<Shop> verifiedShops = mongoTemplate.find(Query.query(shopCriteria), Shop.class);
        if (verifiedShops.isEmpty()) {
            return emptyPage(page, size);
        }

        Map<String, Shop> shopMap = verifiedShops.stream()
                .collect(Collectors.toMap(Shop::getId, s -> s, (a, b) -> a, LinkedHashMap::new));

        Criteria offerCriteria = buildActiveOfferCriteria(
                shopMap.keySet(), categorySlug, discountType, searchQuery, verifiedShops
        );
        if (offerCriteria == null) {
            return emptyPage(page, size);
        }

        Sort sort = "popular".equalsIgnoreCase(sortBy)
                ? Sort.by(Sort.Order.desc("viewCount"), Sort.Order.desc("createdAt"))
                : Sort.by(Sort.Order.desc("createdAt"));

        long total = mongoTemplate.count(Query.query(offerCriteria), Offer.class);
        Query pagedQuery = Query.query(offerCriteria).with(PageRequest.of(page, size, sort));
        List<Offer> offers = mongoTemplate.find(pagedQuery, Offer.class);

        return buildOfferPage(offers, total, page, size, shopMap, Map.of(), favoritedOfferIds);
    }

    private Criteria buildVerifiedActiveShopCriteria(String city, String area) {
        List<Criteria> filters = new ArrayList<>();
        filters.add(Criteria.where("verificationStatus").is(VerificationStatus.VERIFIED));
        filters.add(Criteria.where("active").is(true));
        if (city != null && !city.isBlank()) {
            filters.add(Criteria.where("city").regex("^" + Pattern.quote(city.trim()) + "$", "i"));
        }
        if (area != null && !area.isBlank() && !area.toLowerCase().startsWith("all ")) {
            filters.add(Criteria.where("area").regex("^" + Pattern.quote(area.trim()) + "$", "i"));
        }
        return new Criteria().andOperator(filters);
    }

    private Criteria buildActiveOfferCriteria(
            Collection<String> eligibleShopIds,
            String categorySlug,
            DiscountType discountType,
            String searchQuery,
            Collection<Shop> candidateShops
    ) {
        Instant now = Instant.now();
        List<Criteria> filters = new ArrayList<>();
        filters.add(Criteria.where("shopId").in(eligibleShopIds));
        filters.add(Criteria.where("status").is(OfferStatus.ACTIVE));
        filters.add(Criteria.where("moderationStatus").is(ModerationStatus.APPROVED));
        filters.add(Criteria.where("startDate").lte(now));
        filters.add(Criteria.where("expiryDate").gt(now));

        if (categorySlug != null && !categorySlug.isBlank()) {
            Optional<Category> cat = categoryRepository.findBySlug(categorySlug.trim());
            if (cat.isEmpty()) {
                return null;
            }
            filters.add(Criteria.where("categoryId").is(cat.get().getId()));
        }

        if (discountType != null) {
            filters.add(Criteria.where("discountType").is(discountType));
        }

        if (searchQuery != null && !searchQuery.isBlank()) {
            String quoted = Pattern.quote(searchQuery.trim());
            String lowerQ = searchQuery.trim().toLowerCase();
            List<String> matchingShopIds = candidateShops.stream()
                    .filter(s -> (s.getName() != null && s.getName().toLowerCase().contains(lowerQ))
                            || (s.getArea() != null && s.getArea().toLowerCase().contains(lowerQ)))
                    .map(Shop::getId)
                    .toList();

            List<Criteria> orList = new ArrayList<>();
            orList.add(Criteria.where("title").regex(quoted, "i"));
            orList.add(Criteria.where("description").regex(quoted, "i"));
            if (!matchingShopIds.isEmpty()) {
                orList.add(Criteria.where("shopId").in(matchingShopIds));
            }
            filters.add(new Criteria().orOperator(orList));
        }

        return new Criteria().andOperator(filters);
    }

    private PageResponse<OfferResponse> buildOfferPage(
            List<Offer> offers,
            long total,
            int page,
            int size,
            Map<String, Shop> shopMap,
            Map<String, Double> distanceMap,
            Set<String> favoritedOfferIds
    ) {
        Map<String, Category> catMap = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, c -> c, (a, b) -> a));

        List<OfferResponse> content = offers.stream()
                .map(o -> OfferService.toResponse(
                        o,
                        shopMap.get(o.getShopId()),
                        catMap.get(o.getCategoryId()),
                        favoritedOfferIds != null && favoritedOfferIds.contains(o.getId()),
                        distanceMap.get(o.getShopId())
                ))
                .toList();

        int totalPages = size > 0 ? (int) Math.ceil((double) total / size) : 0;
        return PageResponse.<OfferResponse>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(total)
                .totalPages(totalPages)
                .last(page + 1 >= totalPages)
                .build();
    }

    private PageResponse<OfferResponse> emptyPage(int page, int size) {
        return PageResponse.<OfferResponse>builder()
                .content(List.of())
                .page(page)
                .size(size)
                .totalElements(0)
                .totalPages(0)
                .last(true)
                .build();
    }

    private double roundKm(double km) {
        return Math.round(km * 100.0) / 100.0;
    }
}
