package com.offermap.mall;

import com.offermap.shop.VerificationStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "malls")
@CompoundIndex(name = "idx_malls_city_area", def = "{'city': 1, 'area': 1}")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mall {

    @Id
    private String id;

    private String name;

    @Indexed(unique = true)
    private String slug;

    private String description;

    private String address;

    private String area;

    @Builder.Default
    private String city = "Nashik";

    @Builder.Default
    private String state = "Maharashtra";

    private String pincode;

    private Double latitude;

    private Double longitude;

    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint location;

    private String logoUrl;

    private String coverImageUrl;

    private String openingHours;

    private String contactPhone;

    @Indexed
    private String adminUserId;

    @Indexed
    @Builder.Default
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    private String verifiedBy;

    private Instant verifiedAt;

    private String rejectionReason;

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
