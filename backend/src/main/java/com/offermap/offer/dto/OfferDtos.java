package com.offermap.offer.dto;

import com.offermap.offer.DiscountType;
import com.offermap.offer.ModerationStatus;
import com.offermap.offer.OfferStatus;
import com.offermap.offer.OfferViewEventType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

public final class OfferDtos {

    @Data
    public static class OfferRequest {
        @NotBlank(message = "Offer title is required")
        @Size(max = 200)
        private String title;

        @NotBlank(message = "Description is required")
        private String description;

        @NotBlank(message = "Category is required")
        private String categoryId;

        @NotNull(message = "Discount type is required")
        private DiscountType discountType;

        @DecimalMin(value = "0.0", message = "Discount value must be non-negative")
        private BigDecimal discountValue;

        @Size(max = 80)
        private String discountLabel;

        private String termsAndConditions;

        @Size(max = 50)
        private String promoCode;

        private String imageUrl;

        @NotNull(message = "Start date is required")
        private Instant startDate;

        @NotNull(message = "Expiry date is required")
        private Instant expiryDate;

        private OfferStatus status;
    }

    @Data
    public static class UpdateOfferStatusRequest {
        @NotNull
        private OfferStatus status;
    }

    @Data
    public static class TrackOfferEventRequest {
        @NotNull
        private OfferViewEventType eventType;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OfferResponse {
        private String id;
        private String shopId;
        private String shopName;
        private String shopSlug;
        private String shopArea;
        private String shopCity;
        private String shopAddress;
        private Double shopLatitude;
        private Double shopLongitude;
        private String shopLogoUrl;
        private boolean shopVerified;
        private String mallId;
        private String mallName;
        private String categoryId;
        private String categoryName;
        private String categorySlug;
        private String title;
        private String description;
        private DiscountType discountType;
        private BigDecimal discountValue;
        private String discountLabel;
        private String termsAndConditions;
        private String promoCode;
        private String imageUrl;
        private Instant startDate;
        private Instant expiryDate;
        private OfferStatus status;
        private ModerationStatus moderationStatus;
        private String moderationNote;
        private boolean featured;
        private long viewCount;
        private long directionsClickCount;
        private Double distanceKm;
        private boolean favorited;
        private Instant createdAt;
    }
}
