package com.offermap.offer;

import com.offermap.auth.SecurityUser;
import com.offermap.category.Category;
import com.offermap.category.CategoryRepository;
import com.offermap.common.AuditService;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.favorite.FavoriteRepository;
import com.offermap.offer.dto.OfferDtos.OfferRequest;
import com.offermap.offer.dto.OfferDtos.OfferResponse;
import com.offermap.shop.*;
import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferServiceTest {

    @Mock private OfferRepository offerRepository;
    @Mock private NearbyOfferRepository nearbyOfferRepository;
    @Mock private OfferViewRepository offerViewRepository;
    @Mock private ShopRepository shopRepository;
    @Mock private ShopStaffRepository shopStaffRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private FavoriteRepository favoriteRepository;
    @Mock private ShopService shopService;
    @Mock private AuditService auditService;

    @InjectMocks
    private OfferService offerService;

    private SecurityUser retailer;
    private Shop verifiedShop;
    private Shop pendingShop;
    private Category category;

    @BeforeEach
    void setUp() {
        User u = User.builder()
                .id("ret-1")
                .email("retailer@nashik.in")
                .role(UserRole.INDEPENDENT_RETAILER)
                .status(AccountStatus.ACTIVE)
                .build();
        retailer = new SecurityUser(u);

        verifiedShop = Shop.builder()
                .id("shop-verified")
                .name("College Road Fashion")
                .slug("college-road-fashion")
                .shopType(ShopType.INDEPENDENT)
                .ownerId("ret-1")
                .area("College Road")
                .city("Nashik")
                .address("College Road, Nashik")
                .latitude(20.0063)
                .longitude(73.7582)
                .verificationStatus(VerificationStatus.VERIFIED)
                .active(true)
                .build();
        verifiedShop.syncGeoLocation();

        pendingShop = Shop.builder()
                .id("shop-pending")
                .name("Unverified Shop")
                .shopType(ShopType.INDEPENDENT)
                .ownerId("ret-1")
                .verificationStatus(VerificationStatus.PENDING)
                .active(true)
                .build();

        category = Category.builder()
                .id("cat-1")
                .name("Fashion & Apparel")
                .slug("fashion-apparel")
                .build();
    }

    @Test
    void unverifiedShopCannotPublishActiveOffer() {
        when(shopRepository.findById("shop-pending")).thenReturn(Optional.of(pendingShop));

        OfferRequest req = validRequest();
        req.setStatus(OfferStatus.ACTIVE);

        assertThatThrownBy(() -> offerService.createOffer("shop-pending", retailer, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("verified");
    }

    @Test
    void verifiedShopPublishesActiveOfferWithAutoLabel() {
        when(shopRepository.findById("shop-verified")).thenReturn(Optional.of(verifiedShop));
        when(categoryRepository.findById("cat-1")).thenReturn(Optional.of(category));
        when(offerRepository.save(any(Offer.class))).thenAnswer(inv -> {
            Offer o = inv.getArgument(0);
            o.setId("offer-1");
            return o;
        });

        OfferRequest req = validRequest();
        req.setDiscountLabel(null);
        OfferResponse res = offerService.createOffer("shop-verified", retailer, req);

        assertThat(res.getDiscountLabel()).isEqualTo("30% OFF");
        assertThat(res.getStatus()).isEqualTo(OfferStatus.ACTIVE);
    }

    @Test
    void expiredOfferIsHiddenFromPublicGetOffer() {
        Offer expired = Offer.builder()
                .id("offer-exp")
                .shopId("shop-verified")
                .categoryId("cat-1")
                .createdBy("ret-1")
                .title("Old Deal")
                .description("Expired deal")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.TEN)
                .discountLabel("10% OFF")
                .startDate(Instant.now().minus(10, ChronoUnit.DAYS))
                .expiryDate(Instant.now().minus(1, ChronoUnit.HOURS))
                .status(OfferStatus.ACTIVE)
                .moderationStatus(ModerationStatus.APPROVED)
                .build();

        when(offerRepository.findById("offer-exp")).thenReturn(Optional.of(expired));
        when(shopRepository.findById("shop-verified")).thenReturn(Optional.of(verifiedShop));

        assertThatThrownBy(() -> offerService.getOffer("offer-exp", null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cannotReactivateExpiredOfferWithoutExtendingExpiry() {
        Offer expired = Offer.builder()
                .id("offer-exp-2")
                .shopId("shop-verified")
                .categoryId("cat-1")
                .startDate(Instant.now().minus(5, ChronoUnit.DAYS))
                .expiryDate(Instant.now().minus(1, ChronoUnit.DAYS))
                .status(OfferStatus.EXPIRED)
                .moderationStatus(ModerationStatus.APPROVED)
                .build();

        when(offerRepository.findById("offer-exp-2")).thenReturn(Optional.of(expired));
        when(shopRepository.findById("shop-verified")).thenReturn(Optional.of(verifiedShop));

        assertThatThrownBy(() -> offerService.updateStatus("offer-exp-2", retailer, OfferStatus.ACTIVE))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired");
    }

    private OfferRequest validRequest() {
        OfferRequest req = new OfferRequest();
        req.setTitle("Festive Kurti Sale");
        req.setDescription("Flat 30% discount on all festive wear");
        req.setCategoryId("cat-1");
        req.setDiscountType(DiscountType.PERCENTAGE);
        req.setDiscountValue(BigDecimal.valueOf(30));
        req.setStartDate(Instant.now().minus(1, ChronoUnit.HOURS));
        req.setExpiryDate(Instant.now().plus(7, ChronoUnit.DAYS));
        req.setStatus(OfferStatus.ACTIVE);
        return req;
    }
}
