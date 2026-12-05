package com.offermap.organization.dto;

import com.offermap.shop.MemberStatus;
import com.offermap.shop.VerificationStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

public final class OrganizationDtos {

    @Data
    public static class CreateOrganizationRequest {
        @NotBlank(message = "Organization name is required")
        @Size(max = 200)
        private String name;

        private String description;
        private String logoUrl;
        private String websiteUrl;

        @NotBlank(message = "Contact email is required")
        @Email
        private String contactEmail;

        @Size(max = 20)
        private String contactPhone;

        @Size(max = 30)
        private String gstNumber;
    }

    @Data
    public static class UpdateOrganizationRequest {
        @NotBlank(message = "Organization name is required")
        @Size(max = 200)
        private String name;

        private String description;
        private String logoUrl;
        private String websiteUrl;

        @NotBlank(message = "Contact email is required")
        @Email
        private String contactEmail;

        @Size(max = 20)
        private String contactPhone;

        @Size(max = 30)
        private String gstNumber;
    }

    @Data
    public static class InviteMemberRequest {
        @NotBlank
        @Email
        private String email;

        @NotBlank
        private String role;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrganizationResponse {
        private String id;
        private String name;
        private String slug;
        private String description;
        private String logoUrl;
        private String websiteUrl;
        private String contactEmail;
        private String contactPhone;
        private String gstNumber;
        private String ownerId;
        private VerificationStatus verificationStatus;
        private String rejectionReason;
        private long branchCount;
        private Instant createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrganizationMemberResponse {
        private String id;
        private String organizationId;
        private String userId;
        private String invitedEmail;
        private String role;
        private MemberStatus status;
        private Instant joinedAt;
        private Instant createdAt;
    }
}
