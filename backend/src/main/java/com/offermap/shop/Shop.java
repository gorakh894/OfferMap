package com.offermap.shop;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "shops")
@CompoundIndex(name = "idx_shops_city_area_status", def = "{'city': 1, 'area': 1, 'verificationStatus': 1, 'active': 1}")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Shop {

    @Id
    private String id;

    private String name;

    @Indexed(unique = true)
    private String slug;

    private String description;

    private ShopType shopType;

    @Indexed
    private String ownerId;

    @Indexed
    private String organizationId;

    private String organizationName;

    @Indexed
    private String mallId;

    private String mallName;

    private String branchCode;

    private String floorNumber;

    private String unitNumber;

    private String address;

    @Indexed
    private String area;

    @Indexed
    @Builder.Default
    private String city = "Nashik";

    @Builder.Default
    private String state = "Maharashtra";

    private String pincode;

    private Double latitude;

    private Double longitude;

    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint location;

    private String phone;

    private String email;

    private String openingHours;

    private String logoUrl;

    private String coverImageUrl;

    @Builder.Default
    private List<String> galleryImages = new ArrayList<>();

    @Indexed
    @Builder.Default
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    private String verifiedBy;

    private Instant verifiedAt;

    private String rejectionReason;

    @Indexed
    @Builder.Default
    private boolean active = true;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();

    public void syncGeoLocation() {
        if (latitude != null && longitude != null) {
            this.location = new GeoJsonPoint(longitude, latitude);
        }
    }
}
