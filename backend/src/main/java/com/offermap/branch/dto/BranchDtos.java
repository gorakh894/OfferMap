package com.offermap.branch.dto;

import com.offermap.shop.MemberStatus;
import com.offermap.shop.StaffRole;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

public final class BranchDtos {

    @Data
    public static class CreateBranchRequest {
        @NotBlank(message = "Branch name is required")
        @Size(max = 200)
        private String name;

        private String description;

        @Size(max = 50)
        private String branchCode;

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

        @NotNull
        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        private Double latitude;

        @NotNull
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        private Double longitude;

        @Size(max = 20)
        private String phone;

        @Email
        private String email;

        @Size(max = 150)
        private String openingHours;

        private String logoUrl;
        private String coverImageUrl;
    }

    @Data
    public static class AssignBranchManagerRequest {
        @NotBlank(message = "Manager email is required")
        @Email
        private String email;

        private StaffRole staffRole;
    }

    @Data
    public static class AcceptInvitationRequest {
        @NotBlank(message = "Invitation token is required")
        private String token;

        @Size(min = 2, max = 150)
        private String fullName;

        @Size(min = 8, max = 100)
        private String password;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BranchStaffResponse {
        private String id;
        private String shopId;
        private String shopName;
        private String userId;
        private String userFullName;
        private String invitedEmail;
        private StaffRole staffRole;
        private MemberStatus status;
        private String invitationToken;
        private Instant createdAt;
    }
}
