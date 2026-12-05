package com.offermap.config;

import com.offermap.category.Category;
import com.offermap.category.CategoryRepository;
import com.offermap.mall.Mall;
import com.offermap.mall.MallOffer;
import com.offermap.mall.MallOfferRepository;
import com.offermap.mall.MallRepository;
import com.offermap.offer.DiscountType;
import com.offermap.offer.ModerationStatus;
import com.offermap.offer.Offer;
import com.offermap.offer.OfferRepository;
import com.offermap.offer.OfferStatus;
import com.offermap.organization.Organization;
import com.offermap.organization.OrganizationMember;
import com.offermap.organization.OrganizationMemberRepository;
import com.offermap.organization.OrganizationRepository;
import com.offermap.shop.*;
import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@Profile("dev")
@ConditionalOnProperty(name = "app.seed.dev-data", havingValue = "true")
@Order(2)
@RequiredArgsConstructor
public class DevSeedRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ShopRepository shopRepository;
    private final ShopStaffRepository shopStaffRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository orgMemberRepository;
    private final MallRepository mallRepository;
    private final MallOfferRepository mallOfferRepository;
    private final OfferRepository offerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.existsByEmailIgnoreCase("admin@offermap.in")) {
            return;
        }
        log.info("Seeding OfferMap Nashik pilot data into MongoDB...");
        String demoHash = passwordEncoder.encode("OfferMap@2026");

        User admin = saveUser("admin@offermap.in", "OfferMap Platform Admin", UserRole.PLATFORM_ADMIN, demoHash, "College Road");
        saveUser("aarav@offermap.in", "Aarav Deshmukh", UserRole.CUSTOMER, demoHash, "College Road");
        User retailer = saveUser("retailer@offermap.in", "Priya Kulkarni", UserRole.INDEPENDENT_RETAILER, demoHash, "Gangapur Road");
        User orgAdmin = saveUser("chain@offermap.in", "Rohan Joshi", UserRole.ORGANIZATION_ADMIN, demoHash, "Indira Nagar");
        User branchMgr = saveUser("branch.indira@offermap.in", "Sneha Pawar", UserRole.BRANCH_MANAGER, demoHash, "Indira Nagar");
        User mallAdmin = saveUser("mall@offermap.in", "Vikram Shinde", UserRole.MALL_ADMIN, demoHash, "Untwadi");

        Category fashion = category("fashion-apparel");
        Category dining = category("food-dining");
        Category electronics = category("electronics-gadgets");
        Category groceries = category("groceries-supermarkets");
        Category beauty = category("beauty-wellness");
        Category fitness = category("sports-fitness");

        Shop fashionShop = saveShop("Kulkarni Heritage Boutique", "kulkarni-heritage-boutique", ShopType.INDEPENDENT,
                retailer.getId(), null, null, null, null, "14, Near Kulkarni Garden, College Road", "College Road",
                20.0065, 73.7586, "0253-2571122", "10:30 AM - 9:30 PM", admin.getId(), null);

        Shop cafeShop = saveShop("Godavari Roast & Bake", "godavari-roast-bake", ShopType.INDEPENDENT,
                retailer.getId(), null, null, null, null, "Shop 3, D'Souza Colony, Gangapur Road", "Gangapur Road",
                20.0148, 73.7495, "0253-2348899", "8:30 AM - 11:00 PM", admin.getId(), null);

        Shop techShop = saveShop("Nashik Tech Plaza", "nashik-tech-plaza", ShopType.INDEPENDENT,
                retailer.getId(), null, null, null, null, "MG Road, Near Jehan Circle Link", "MG Road",
                20.0019, 73.7854, "0253-2503344", "10:00 AM - 9:00 PM", admin.getId(), null);

        Shop salonShop = saveShop("Aura Glow Studio", "aura-glow-studio", ShopType.INDEPENDENT,
                retailer.getId(), null, null, null, null, "Ramkund Lane, Panchavati", "Panchavati",
                20.0110, 73.7962, "0253-2624411", "10:00 AM - 8:30 PM", admin.getId(), null);

        Organization org = organizationRepository.save(Organization.builder()
                .name("Sahyadri Fresh Mart")
                .slug("sahyadri-fresh-mart")
                .description("Nashik's trusted neighborhood supermarket & daily essentials chain.")
                .contactEmail("chain@offermap.in")
                .contactPhone("0253-2409000")
                .gstNumber("27AABCS1429B1ZB")
                .ownerId(orgAdmin.getId())
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedBy(admin.getId())
                .verifiedAt(Instant.now())
                .build());

        orgMemberRepository.save(OrganizationMember.builder()
                .organizationId(org.getId())
                .userId(orgAdmin.getId())
                .invitedEmail(orgAdmin.getEmail())
                .role(UserRole.ORGANIZATION_ADMIN.name())
                .status(MemberStatus.ACTIVE)
                .joinedAt(Instant.now())
                .build());

        Shop indiraBranch = saveShop("Sahyadri Fresh Mart — Indira Nagar", "sahyadri-mart-indira-nagar", ShopType.BRANCH,
                null, org.getId(), org.getName(), null, null, "Plot 12, Rane Nagar Chowk, Indira Nagar", "Indira Nagar",
                19.9746, 73.7815, "0253-2391100", "7:30 AM - 10:30 PM", admin.getId(), "SFM-IND-01");

        Shop nashikRoadBranch = saveShop("Sahyadri Fresh Mart — Nashik Road", "sahyadri-mart-nashik-road", ShopType.BRANCH,
                null, org.getId(), org.getName(), null, null, "Near Bitco Point, Nashik Road", "Nashik Road",
                19.9535, 73.8332, "0253-2462200", "7:30 AM - 10:30 PM", admin.getId(), "SFM-NRD-02");

        shopStaffRepository.save(ShopStaff.builder()
                .shopId(indiraBranch.getId())
                .shopName(indiraBranch.getName())
                .userId(branchMgr.getId())
                .userFullName(branchMgr.getFullName())
                .invitedEmail(branchMgr.getEmail())
                .staffRole(StaffRole.BRANCH_MANAGER)
                .status(MemberStatus.ACTIVE)
                .assignedBy(orgAdmin.getId())
                .build());

        Mall ccm = Mall.builder()
                .name("Nashik City Centre Mall")
                .slug("nashik-city-centre-mall")
                .description("Premier shopping, dining, and entertainment hub at Untwadi, Nashik.")
                .address("Lawate Nagar, Untwadi Road, Nashik")
                .area("Untwadi")
                .city("Nashik")
                .state("Maharashtra")
                .pincode("422002")
                .latitude(19.9918)
                .longitude(73.7606)
                .openingHours("10:30 AM - 10:00 PM")
                .contactPhone("0253-2319900")
                .adminUserId(mallAdmin.getId())
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedBy(admin.getId())
                .verifiedAt(Instant.now())
                .build();
        ccm.syncGeoLocation();
        ccm = mallRepository.save(ccm);

        Shop mallFootwear = saveShop("Stride Lab Footwear (City Centre)", "stride-lab-ccm", ShopType.MALL_STORE,
                retailer.getId(), null, null, ccm.getId(), ccm.getName(),
                "1st Floor, Unit 108, Nashik City Centre Mall, Untwadi", "Untwadi", 19.9919, 73.7608,
                "0253-2319955", "11:00 AM - 9:30 PM", admin.getId(), null);
        mallFootwear.setFloorNumber("1st Floor");
        mallFootwear.setUnitNumber("108");
        shopRepository.save(mallFootwear);

        Instant now = Instant.now();
        mallOfferRepository.save(MallOffer.builder()
                .mallId(ccm.getId())
                .mallName(ccm.getName())
                .mallArea(ccm.getArea())
                .mallCity(ccm.getCity())
                .categoryId(fashion.getId())
                .categoryName(fashion.getName())
                .createdBy(mallAdmin.getId())
                .title("Nashik Weekend Shopping Carnival")
                .description("Complimentary parking & flat ₹500 mall voucher on weekend shopping above ₹3,999 across participating City Centre Mall outlets.")
                .bannerLabel("MALL CARNIVAL")
                .termsAndConditions("Valid Friday to Sunday at City Centre Mall customer helpdesk on same-day bills.")
                .startDate(now.minus(1, ChronoUnit.DAYS))
                .expiryDate(now.plus(30, ChronoUnit.DAYS))
                .status(OfferStatus.ACTIVE)
                .viewCount(412)
                .build());

        createOffer(fashionShop.getId(), fashion.getId(), retailer.getId(), "End of Season Ethnic & Kurti Sale",
                "Flat 40% OFF on handloom kurtis, festive sarees, and menswear sets.",
                DiscountType.PERCENTAGE, BigDecimal.valueOf(40), "40% OFF", "FESTIVE40",
                "Valid on tagged seasonal merchandise. Show OfferMap deal screen at billing.",
                now.minus(2, ChronoUnit.DAYS), now.plus(20, ChronoUnit.DAYS), true, 328, 64);

        createOffer(cafeShop.getId(), dining.getId(), retailer.getId(), "Buy 1 Get 1 Artisanal Cold Brew & Croissant",
                "Order any signature cold brew and enjoy a second handcrafted beverage or butter croissant free.",
                DiscountType.BOGO, null, "Buy 1 Get 1", "BOGOJAVA",
                "Valid daily between 11 AM and 7 PM for dine-in and takeaway.",
                now.minus(1, ChronoUnit.DAYS), now.plus(14, ChronoUnit.DAYS), true, 495, 112);

        createOffer(techShop.getId(), electronics.getId(), retailer.getId(), "Flat ₹1,500 OFF on Wireless Earbuds & Smartwatches",
                "Instant ₹1,500 store discount on flagship ANC earbuds and AMOLED smartwatches above ₹5,999.",
                DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(1500), "Flat ₹1,500 OFF", "TECH1500",
                "Valid on in-store purchases only. One redemption per customer.",
                now.minus(3, ChronoUnit.DAYS), now.plus(25, ChronoUnit.DAYS), true, 276, 51);

        createOffer(salonShop.getId(), beauty.getId(), retailer.getId(), "35% OFF Hair Spa & Grooming Combo",
                "Relaxing Moroccan oil hair spa + haircut & styling package at 35% off.",
                DiscountType.PERCENTAGE, BigDecimal.valueOf(35), "35% OFF", "GLOW35",
                "Prior phone appointment recommended on weekends.",
                now.minus(1, ChronoUnit.DAYS), now.plus(18, ChronoUnit.DAYS), false, 164, 29);

        createOffer(indiraBranch.getId(), groceries.getId(), branchMgr.getId(), "Weekend Fresh Basket & Dry Fruits Deal",
                "Save 20% on organic Nashik grapes, Alphonso mangoes, and premium dry fruit packs.",
                DiscountType.PERCENTAGE, BigDecimal.valueOf(20), "20% OFF", "FRESH20",
                "Applicable exclusively at Sahyadri Fresh Mart Indira Nagar branch.",
                now.minus(1, ChronoUnit.DAYS), now.plus(12, ChronoUnit.DAYS), true, 241, 48);

        createOffer(nashikRoadBranch.getId(), groceries.getId(), orgAdmin.getId(), "Monthly Ration Bundle — Flat ₹300 OFF",
                "Get ₹300 instant discount on grocery baskets above ₹2,499 at Nashik Road branch.",
                DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(300), "Flat ₹300 OFF", "NRD300",
                "Valid on billing above ₹2,499 excluding edible oil.",
                now.minus(1, ChronoUnit.DAYS), now.plus(15, ChronoUnit.DAYS), false, 138, 22);

        createOffer(mallFootwear.getId(), fitness.getId(), retailer.getId(), "25% OFF Running Shoes & Athleisure",
                "Upgrade your morning run with 25% OFF lightweight trainers at City Centre Mall.",
                DiscountType.PERCENTAGE, BigDecimal.valueOf(25), "25% OFF", "STRIDE25",
                "Valid at Stride Lab Unit 108, City Centre Mall.",
                now.minus(2, ChronoUnit.DAYS), now.plus(21, ChronoUnit.DAYS), true, 209, 44);

        log.info("OfferMap MongoDB Nashik seed complete (customer=aarav@offermap.in, retailer=retailer@offermap.in, admin=admin@offermap.in, pass=OfferMap@2026)");
    }

    private User saveUser(String email, String name, UserRole role, String hash, String area) {
        return userRepository.save(User.builder()
                .email(email)
                .fullName(name)
                .passwordHash(hash)
                .role(role)
                .status(AccountStatus.ACTIVE)
                .emailVerified(true)
                .preferredCity("Nashik")
                .preferredArea(area)
                .build());
    }

    private Category category(String slug) {
        return categoryRepository.findBySlug(slug).orElseThrow();
    }

    private Shop saveShop(String name, String slug, ShopType type, String ownerId, String orgId, String orgName,
                          String mallId, String mallName, String address, String area, double lat, double lng,
                          String phone, String hours, String verifiedBy, String branchCode) {
        Shop shop = Shop.builder()
                .name(name)
                .slug(slug)
                .description(name + " — trusted local outlet in " + area + ", Nashik.")
                .shopType(type)
                .ownerId(ownerId)
                .organizationId(orgId)
                .organizationName(orgName)
                .mallId(mallId)
                .mallName(mallName)
                .branchCode(branchCode)
                .address(address)
                .area(area)
                .city("Nashik")
                .state("Maharashtra")
                .pincode("422005")
                .latitude(lat)
                .longitude(lng)
                .phone(phone)
                .openingHours(hours)
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedBy(verifiedBy)
                .verifiedAt(Instant.now())
                .active(true)
                .build();
        shop.syncGeoLocation();
        return shopRepository.save(shop);
    }

    private void createOffer(String shopId, String catId, String creatorId, String title, String desc,
                             DiscountType type, BigDecimal val, String label, String code, String terms,
                             Instant start, Instant expiry, boolean featured, long views, long clicks) {
        offerRepository.save(Offer.builder()
                .shopId(shopId)
                .categoryId(catId)
                .createdBy(creatorId)
                .title(title)
                .description(desc)
                .discountType(type)
                .discountValue(val)
                .discountLabel(label)
                .promoCode(code)
                .termsAndConditions(terms)
                .startDate(start)
                .expiryDate(expiry)
                .status(OfferStatus.ACTIVE)
                .moderationStatus(ModerationStatus.APPROVED)
                .featured(featured)
                .viewCount(views)
                .directionsClickCount(clicks)
                .build());
    }
}
