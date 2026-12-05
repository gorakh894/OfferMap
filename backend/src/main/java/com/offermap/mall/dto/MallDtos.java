package com.offermap.mall.dto;

import com.offermap.offer.OfferStatus;
import com.offermap.shop.VerificationStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

public final class MallDtos {

    @Data
    public static class MallRequest {
        @NotBlank(message = "Mall name is required")
        @Size(max = 200)
        private String name;

        private String description;

        @NotBlank(message = "Address is required")
        @Size(max = 500)
        private String address;

        @NotBlank(message = "Area is required")
        @Size(max = 120)
        private String area;

        @NotBlank(message = "City is required")
        @Size(max = 100)
        private String city;

        @Size(max = 100)
        private String state;

        @Size(max = 15)
        private String pincode;

        @NotNull
        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        private Double latitude;

        @NotNull
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        private Double longitude;

        private String logoUrl;
        private String coverImageUrl;

        @Size(max = 150)
        private String openingHours;

        @Size(max = 20)
        private String contactPhone;
    }

    @Data
    public static class MallStoreRequest {
        @NotBlank(message = "Store name is required")
        @Size(max = 200)
        private String name;

        private String description;

        @Size(max = 30)
        private String floorNumber;

        @Size(max = 30)
        private String unitNumber;

        @Size(max = 20)
        private String phone;

        @Email
        private String email;

        @Email(message = "Store manager email must be valid")
        private String managerEmail;

        @Size(max = 150)
        private String openingHours;

        private String logoUrl;
    }

    @Data
    public static class MallOfferRequest {
        @NotBlank(message = "Promotion title is required")
        @Size(max = 200)
        private String title;

        @NotBlank(message = "Description is required")
        private String description;

        private String categoryId;

        @Size(max = 100)
        private String bannerLabel;

        private String termsAndConditions;
        private String imageUrl;

        @NotNull
        private Instant startDate;

        @NotNull
        private Instant expiryDate;

        private OfferStatus status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MallResponse {
        private String id;
        private String name;
        private String slug;
        private String description;
        private String address;
        private String area;
        private String city;
        private String state;
        private String pincode;
        private Double latitude;
        private Double longitude;
        private String logoUrl;
        private String coverImageUrl;
        private String openingHours;
        private String contactPhone;
        private String adminUserId;
        private VerificationStatus verificationStatus;
        private String rejectionReason;
        private long storeCount;
        private long activeMallOfferCount;
        private Instant createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MallOfferResponse {
        private String id;
        private String mallId;
        private String mallName;
        private String mallArea;
        private String mallCity;
        private String categoryId;
        private String categoryName;
        private String title;
        private String description;
        private String bannerLabel;
        private String termsAndConditions;
        private String imageUrl;
        private Instant startDate;
        private Instant expiryDate;
        private OfferStatus status;
        private long viewCount;
        private Instant createdAt;
    }
}
