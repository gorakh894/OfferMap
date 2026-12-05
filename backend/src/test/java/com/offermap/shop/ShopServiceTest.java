package com.offermap.shop;

import com.offermap.auth.SecurityUser;
import com.offermap.common.AuditService;
import com.offermap.exception.ForbiddenException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.mall.MallRepository;
import com.offermap.offer.NearbyOfferRepository;
import com.offermap.organization.OrganizationRepository;
import com.offermap.shop.dto.ShopDtos.CreateShopRequest;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShopServiceTest {

    @Mock private ShopRepository shopRepository;
    @Mock private ShopStaffRepository shopStaffRepository;
    @Mock private MallRepository mallRepository;
    @Mock private OrganizationRepository organizationRepository;
    @Mock private NearbyOfferRepository nearbyOfferRepository;
    @Mock private AuditService auditService;

    @InjectMocks
    private ShopService shopService;

    private SecurityUser userWithRole(String id, UserRole role) {
        return new SecurityUser(User.builder()
                .id(id)
                .email(role.name().toLowerCase() + "@offermap.in")
                .passwordHash("hash")
                .fullName("Test User")
                .role(role)
                .status(AccountStatus.ACTIVE)
                .build());
    }

    @Test
    void customerCannotCreateShop() {
        SecurityUser customer = userWithRole("cust-1", UserRole.CUSTOMER);
        CreateShopRequest req = new CreateShopRequest();
        req.setName("Sneaker Hub");
        req.setAddress("College Road");
        req.setArea("College Road");
        req.setCity("Nashik");
        req.setLatitude(20.0063);
        req.setLongitude(73.7582);

        assertThatThrownBy(() -> shopService.createShop(customer, req))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void retailerCreatesIndependentShopWithGeoJsonPointPendingVerification() {
        SecurityUser retailer = userWithRole("ret-1", UserRole.INDEPENDENT_RETAILER);
        when(shopRepository.save(any(Shop.class))).thenAnswer(inv -> {
            Shop s = inv.getArgument(0);
            s.setId("shop-1");
            assertThat(s.getLocation()).isNotNull();
            assertThat(s.getLocation().getX()).isEqualTo(73.7582); // longitude first
            assertThat(s.getLocation().getY()).isEqualTo(20.0063); // latitude second
            return s;
        });

        CreateShopRequest req = new CreateShopRequest();
        req.setName("Nashik Footwear Studio");
        req.setAddress("Near Kulkarni Garden, College Road");
        req.setArea("College Road");
        req.setCity("Nashik");
        req.setLatitude(20.0063);
        req.setLongitude(73.7582);

        ShopResponse res = shopService.createShop(retailer, req);
        assertThat(res.getVerificationStatus()).isEqualTo(VerificationStatus.PENDING);
        assertThat(res.getShopType()).isEqualTo(ShopType.INDEPENDENT);
        assertThat(res.getCity()).isEqualTo("Nashik");
    }

    @Test
    void unverifiedShopIsHiddenFromAnonymousViewers() {
        Shop pendingShop = Shop.builder()
                .id("shop-hidden")
                .name("Hidden Shop")
                .shopType(ShopType.INDEPENDENT)
                .verificationStatus(VerificationStatus.PENDING)
                .active(true)
                .build();

        when(shopRepository.findById("shop-hidden")).thenReturn(Optional.of(pendingShop));

        assertThatThrownBy(() -> shopService.getShop("shop-hidden", null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void organizationAdminCannotPublishBranchSpecificOffers() {
        SecurityUser orgAdmin = userWithRole("org-admin-1", UserRole.ORGANIZATION_ADMIN);
        Shop branch = Shop.builder()
                .id("branch-1")
                .name("Chain - College Road")
                .shopType(ShopType.BRANCH)
                .organizationId("org-1")
                .build();

        assertThatThrownBy(() -> shopService.assertCanPublishOffersForShop(branch, orgAdmin))
                .isInstanceOf(ForbiddenException.class);
    }
}
