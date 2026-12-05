package com.offermap.analytics;

import com.offermap.auth.CurrentUser;
import com.offermap.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/retailer")
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','BRANCH_MANAGER','MALL_ADMIN')")
    public ResponseEntity<ApiResponse<AnalyticsService.RetailerAnalyticsResponse>> retailerAnalytics() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getRetailerOrBranchAnalytics(CurrentUser.require())));
    }

    @GetMapping("/organization/{orgId}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<AnalyticsService.OrganizationAnalyticsResponse>> organizationAnalytics(@PathVariable String orgId) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getOrganizationAnalytics(orgId, CurrentUser.require())));
    }

    @GetMapping("/mall/{mallId}")
    @PreAuthorize("hasAnyRole('MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<AnalyticsService.MallAnalyticsResponse>> mallAnalytics(@PathVariable String mallId) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getMallAnalytics(mallId, CurrentUser.require())));
    }
}
