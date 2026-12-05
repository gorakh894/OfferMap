package com.offermap.offer;

import com.offermap.category.Category;
import com.offermap.category.CategoryRepository;
import com.offermap.common.PageResponse;
import com.offermap.offer.dto.OfferDtos.OfferResponse;
import com.offermap.shop.Shop;
import com.offermap.shop.ShopRepository;
import com.offermap.shop.ShopType;
import com.offermap.shop.VerificationStatus;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeospatialIndex;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class MongoGeospatialIntegrationTest {

    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private ShopRepository shopRepository;
    @Autowired private OfferRepository offerRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private NearbyOfferRepository nearbyOfferRepository;

    private Category fashion;

    @BeforeEach
    void setUp() {
        offerRepository.deleteAll();
        shopRepository.deleteAll();
        boolean hasLocationGeo = mongoTemplate.indexOps(Shop.class).getIndexInfo().stream()
                .flatMap(i -> i.getIndexFields().stream())
                .anyMatch(f -> "location".equals(f.getKey()));
        if (!hasLocationGeo) {
            mongoTemplate.indexOps(Shop.class).ensureIndex(
                    new GeospatialIndex("location").named("idx_shops_location_2dsphere").typed(GeoSpatialIndexType.GEO_2DSPHERE)
            );
        }
        fashion = categoryRepository.findBySlug("fashion-apparel")
                .orElseGet(() -> categoryRepository.save(Category.builder()
                        .name("Fashion & Apparel")
                        .slug("fashion-apparel")
                        .active(true)
                        .build()));
    }

    @AfterEach
    void tearDown() {
        offerRepository.deleteAll();
        shopRepository.deleteAll();
    }

    @Test
    void geoNearFiltersByRadiusVerificationAndExpiryInRealMongoDb() {
        // Center: Nashik Central (19.9975, 73.7898)
        Shop nearVerified = Shop.builder()
                .name("College Road Store")
                .slug("test-near-verified")
                .shopType(ShopType.INDEPENDENT)
                .area("College Road")
                .city("Nashik")
                .address("College Road")
                .latitude(20.0063)
                .longitude(73.7582)
                .verificationStatus(VerificationStatus.VERIFIED)
                .active(true)
                .build();
        nearVerified.syncGeoLocation();
        nearVerified = shopRepository.save(nearVerified);

        Shop nearUnverified = Shop.builder()
                .name("Unverified Nearby Store")
                .slug("test-near-pending")
                .shopType(ShopType.INDEPENDENT)
                .area("MG Road")
                .city("Nashik")
                .address("MG Road")
                .latitude(20.0020)
                .longitude(73.7850)
                .verificationStatus(VerificationStatus.PENDING)
                .active(true)
                .build();
        nearUnverified.syncGeoLocation();
        nearUnverified = shopRepository.save(nearUnverified);

        Shop farVerified = Shop.builder()
                .name("Pune Far Store")
                .slug("test-far-verified")
                .shopType(ShopType.INDEPENDENT)
                .area("FC Road")
                .city("Pune")
                .address("FC Road, Pune")
                .latitude(18.5228)
                .longitude(73.8414)
                .verificationStatus(VerificationStatus.VERIFIED)
                .active(true)
                .build();
        farVerified.syncGeoLocation();
        farVerified = shopRepository.save(farVerified);

        Instant now = Instant.now();
        offerRepository.save(Offer.builder()
                .shopId(nearVerified.getId())
                .categoryId(fashion.getId())
                .createdBy("u1")
                .title("Active College Road Deal")
                .description("30% off")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(30))
                .discountLabel("30% OFF")
                .startDate(now.minus(1, ChronoUnit.DAYS))
                .expiryDate(now.plus(5, ChronoUnit.DAYS))
                .status(OfferStatus.ACTIVE)
                .moderationStatus(ModerationStatus.APPROVED)
                .build());

        offerRepository.save(Offer.builder()
                .shopId(nearVerified.getId())
                .categoryId(fashion.getId())
                .createdBy("u1")
                .title("Expired Deal")
                .description("Expired")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(10))
                .discountLabel("10% OFF")
                .startDate(now.minus(5, ChronoUnit.DAYS))
                .expiryDate(now.minus(1, ChronoUnit.HOURS))
                .status(OfferStatus.ACTIVE)
                .moderationStatus(ModerationStatus.APPROVED)
                .build());

        offerRepository.save(Offer.builder()
                .shopId(nearUnverified.getId())
                .categoryId(fashion.getId())
                .createdBy("u2")
                .title("Unverified Store Deal")
                .description("Should be excluded")
                .discountType(DiscountType.BOGO)
                .discountLabel("Buy 1 Get 1")
                .startDate(now.minus(1, ChronoUnit.DAYS))
                .expiryDate(now.plus(5, ChronoUnit.DAYS))
                .status(OfferStatus.ACTIVE)
                .moderationStatus(ModerationStatus.APPROVED)
                .build());

        offerRepository.save(Offer.builder()
                .shopId(farVerified.getId())
                .categoryId(fashion.getId())
                .createdBy("u3")
                .title("Pune Deal")
                .description("Too far for 5km Nashik search")
                .discountType(DiscountType.BOGO)
                .discountLabel("Buy 1 Get 1")
                .startDate(now.minus(1, ChronoUnit.DAYS))
                .expiryDate(now.plus(5, ChronoUnit.DAYS))
                .status(OfferStatus.ACTIVE)
                .moderationStatus(ModerationStatus.APPROVED)
                .build());

        PageResponse<ShopResponse> nearbyShops = nearbyOfferRepository.findNearbyShops(
                19.9975, 73.7898, 5.0, null, null, 0, 10
        );
        assertThat(nearbyShops.getContent()).hasSize(1);
        assertThat(nearbyShops.getContent().get(0).getName()).isEqualTo("College Road Store");
        assertThat(nearbyShops.getContent().get(0).getDistanceKm()).isBetween(2.0, 5.0);

        PageResponse<OfferResponse> nearbyOffers = nearbyOfferRepository.findNearbyOffers(
                19.9975, 73.7898, 5.0, "fashion-apparel", null, null, null, null, "nearest", 0, 10, Set.of()
        );
        assertThat(nearbyOffers.getTotalElements()).isEqualTo(1);
        assertThat(nearbyOffers.getContent().get(0).getTitle()).isEqualTo("Active College Road Deal");
    }
}
