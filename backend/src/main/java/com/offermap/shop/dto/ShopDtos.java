package com.offermap.shop.dto;

import com.offermap.shop.ShopType;
import com.offermap.shop.VerificationStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

public final class ShopDtos {

    @Data
    public static class CreateShopRequest {
        @NotBlank(message = "Shop name is required")
        @Size(max = 200)
        private String name;

        private String description;
        private ShopType shopType;
        private String mallId;

        @Size(max = 30)
        private String floorNumber;

        @Size(max = 30)
        private String unitNumber;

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

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0")
        @DecimalMax(value = "90.0")
        private Double latitude;

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0")
        @DecimalMax(value = "180.0")
        private Double longitude;

        @Size(max = 20)
        private String phone;

        @Email
        private String email;

        @Size(max = 150)
        private String openingHours;

        private String logoUrl;
        private String coverImageUrl;
        private List<String> galleryImages;
    }

    @Data
    public static class UpdateShopRequest {
        @NotBlank(message = "Shop name is required")
        @Size(max = 200)
        private String name;

        private String description;

        @Size(max = 30)
        private String floorNumber;

        @Size(max = 30)
        private String unitNumber;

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
        @DecimalMin(value = "-90.0")
        @DecimalMax(value = "90.0")
        private Double latitude;

        @NotNull
        @DecimalMin(value = "-180.0")
        @DecimalMax(value = "180.0")
        private Double longitude;

        @Size(max = 20)
        private String phone;

        @Email
        private String email;

        @Size(max = 150)
        private String openingHours;

        private String logoUrl;
        private String coverImageUrl;
        private List<String> galleryImages;
        private Boolean active;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShopResponse {
        private String id;
        private String name;
        private String slug;
        private String description;
        private ShopType shopType;
        private String ownerId;
        private String organizationId;
        private String organizationName;
        private String mallId;
        private String mallName;
        private String branchCode;
        private String floorNumber;
        private String unitNumber;
        private String address;
        private String area;
        private String city;
        private String state;
        private String pincode;
        private Double latitude;
        private Double longitude;
        private String phone;
        private String email;
        private String openingHours;
        private String logoUrl;
        private String coverImageUrl;
        private List<String> galleryImages;
        private VerificationStatus verificationStatus;
        private String rejectionReason;
        private boolean active;
        private Double distanceKm;
        private Instant createdAt;
    }
}
