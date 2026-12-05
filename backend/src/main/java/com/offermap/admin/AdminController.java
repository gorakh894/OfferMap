package com.offermap.admin;

import com.offermap.admin.AdminService.AuditLogResponse;
import com.offermap.auth.CurrentUser;
import com.offermap.auth.dto.AuthDtos.UserProfileResponse;
import com.offermap.common.ApiResponse;
import com.offermap.common.PageResponse;
import com.offermap.mall.dto.MallDtos.MallResponse;
import com.offermap.offer.ModerationStatus;
import com.offermap.offer.dto.OfferDtos.OfferResponse;
import com.offermap.organization.dto.OrganizationDtos.OrganizationResponse;
import com.offermap.shop.VerificationStatus;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import com.offermap.user.AccountStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AdminService.AdminDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboard()));
    }

    @GetMapping("/verification/pending")
    public ResponseEntity<ApiResponse<AdminService.PendingVerificationsResponse>> pendingVerifications() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getPendingVerifications()));
    }

    @PatchMapping("/shops/{id}/verify")
    public ResponseEntity<ApiResponse<ShopResponse>> verifyShop(
            @PathVariable String id,
            @Valid @RequestBody VerifyDecisionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Shop verification updated",
                adminService.verifyShop(id, CurrentUser.require(), request.getStatus(), request.getReason())));
    }

    @PatchMapping("/organizations/{id}/verify")
    public ResponseEntity<ApiResponse<OrganizationResponse>> verifyOrganization(
            @PathVariable String id,
            @Valid @RequestBody VerifyDecisionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Organization verification updated",
                adminService.verifyOrganization(id, CurrentUser.require(), request.getStatus(), request.getReason())));
    }

    @PatchMapping("/malls/{id}/verify")
    public ResponseEntity<ApiResponse<MallResponse>> verifyMall(
            @PathVariable String id,
            @Valid @RequestBody VerifyDecisionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Mall verification updated",
                adminService.verifyMall(id, CurrentUser.require(), request.getStatus(), request.getReason())));
    }

    @GetMapping("/offers")
    public ResponseEntity<ApiResponse<PageResponse<OfferResponse>>> listOffers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listOffersForModeration(page, size)));
    }

    @PatchMapping("/offers/{id}/moderate")
    public ResponseEntity<ApiResponse<OfferResponse>> moderateOffer(
            @PathVariable String id,
            @Valid @RequestBody ModerateOfferRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Offer moderated",
                adminService.moderateOffer(id, CurrentUser.require(), request.getModerationStatus(), request.getNote())));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<UserProfileResponse>>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(page, size)));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateUserStatus(
            @PathVariable String id,
            @Valid @RequestBody UpdateAccountStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated",
                adminService.updateUserStatus(id, CurrentUser.require(), request.getStatus())));
    }

    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<PageResponse<ReportController.ReportResponse>>> listReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listReports(page, size)));
    }

    @PatchMapping("/reports/{id}")
    public ResponseEntity<ApiResponse<ReportController.ReportResponse>> resolveReport(
            @PathVariable String id,
            @Valid @RequestBody ResolveReportRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Report updated",
                adminService.resolveReport(id, CurrentUser.require(), request.getStatus(), request.getNote())));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listAuditLogs(page, size)));
    }

    @Data
    public static class VerifyDecisionRequest {
        @NotNull
        private VerificationStatus status;
        private String reason;
    }

    @Data
    public static class ModerateOfferRequest {
        @NotNull
        private ModerationStatus moderationStatus;
        private String note;
    }

    @Data
    public static class UpdateAccountStatusRequest {
        @NotNull
        private AccountStatus status;
    }

    @Data
    public static class ResolveReportRequest {
        @NotBlank
        private String status;
        private String note;
    }
}
