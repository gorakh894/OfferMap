package com.offermap.offer;

import com.offermap.category.Category;
import com.offermap.category.CategoryRepository;
import com.offermap.common.PageResponse;
import com.offermap.offer.dto.OfferDtos.OfferResponse;
import com.offermap.shop.Shop;
import com.offermap.shop.ShopType;
import com.offermap.shop.VerificationStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.NearQuery;
import org.springframework.data.mongodb.core.query.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NearbyOfferRepositoryTest {

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private NearbyOfferRepository nearbyOfferRepository;

    @Test
    void findNearbyOffers_executesMongoGeoNearSphericalQueryAndReturnsSortedDistance() {
        Shop shop = Shop.builder()
                .id("shop-1")
                .name("College Road Store")
                .slug("college-road-store")
                .shopType(ShopType.INDEPENDENT)
                .area("College Road")
                .city("Nashik")
                .address("College Road, Nashik")
                .latitude(20.0063)
                .longitude(73.7582)
                .verificationStatus(VerificationStatus.VERIFIED)
                .active(true)
                .build();
        shop.syncGeoLocation();

        Category cat = Category.builder()
                .id("cat-1")
                .name("Fashion & Apparel")
                .slug("fashion-apparel")
                .build();

        Offer offer = Offer.builder()
                .id("offer-1")
                .shopId("shop-1")
                .categoryId("cat-1")
                .title("Festive Sale")
                .description("30% off")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(30))
                .discountLabel("30% OFF")
                .startDate(Instant.now().minus(1, ChronoUnit.DAYS))
                .expiryDate(Instant.now().plus(5, ChronoUnit.DAYS))
                .status(OfferStatus.ACTIVE)
                .moderationStatus(ModerationStatus.APPROVED)
                .createdAt(Instant.now())
                .build();

        GeoResults<Shop> geoResults = new GeoResults<>(
                List.of(new GeoResult<>(shop, new Distance(1.42, Metrics.KILOMETERS)))
        );

        when(mongoTemplate.geoNear(any(NearQuery.class), eq(Shop.class))).thenReturn(geoResults);
        when(categoryRepository.findBySlug("fashion-apparel")).thenReturn(Optional.of(cat));
        when(categoryRepository.findAll()).thenReturn(List.of(cat));
        when(mongoTemplate.find(any(Query.class), eq(Offer.class))).thenReturn(List.of(offer));

        PageResponse<OfferResponse> result = nearbyOfferRepository.findNearbyOffers(
                19.9975, 73.7898, 5.0, "fashion-apparel", DiscountType.PERCENTAGE,
                "Festive", "Nashik", "College Road", "nearest", 0, 12, Set.of("offer-1")
        );

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getDistanceKm()).isEqualTo(1.42);
        assertThat(result.getContent().get(0).isFavorited()).isTrue();

        ArgumentCaptor<NearQuery> captor = ArgumentCaptor.forClass(NearQuery.class);
        verify(mongoTemplate).geoNear(captor.capture(), eq(Shop.class));
        assertThat(captor.getValue().isSpherical()).isTrue();
    }
}
