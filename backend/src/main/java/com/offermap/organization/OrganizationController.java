package com.offermap.organization;

import com.offermap.auth.CurrentUser;
import com.offermap.branch.BranchService;
import com.offermap.branch.dto.BranchDtos.CreateBranchRequest;
import com.offermap.common.ApiResponse;
import com.offermap.organization.dto.OrganizationDtos.*;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService organizationService;
    private final BranchService branchService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<OrganizationResponse>> create(@Valid @RequestBody CreateOrganizationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Organization created and pending verification",
                        organizationService.createOrganization(CurrentUser.require(), request)));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<List<OrganizationResponse>>> myOrganizations() {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.getMyOrganizations(CurrentUser.require())));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','BRANCH_MANAGER','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<OrganizationResponse>> get(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.getOrganization(id, CurrentUser.require())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<OrganizationResponse>> update(
            @PathVariable String id,
            @Valid @RequestBody UpdateOrganizationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Organization updated",
                organizationService.updateOrganization(id, CurrentUser.require(), request)));
    }

    @PostMapping("/{id}/branches")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<ShopResponse>> createBranch(
            @PathVariable String id,
            @Valid @RequestBody CreateBranchRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Branch created",
                        branchService.createBranch(id, CurrentUser.require(), request)));
    }

    @GetMapping("/{id}/branches")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','BRANCH_MANAGER','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<List<ShopResponse>>> listBranches(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(branchService.listBranchesForOrganization(id, CurrentUser.require())));
    }

    @PostMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<OrganizationMemberResponse>> inviteMember(
            @PathVariable String id,
            @Valid @RequestBody InviteMemberRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Member invited",
                        organizationService.inviteMember(id, CurrentUser.require(), request)));
    }

    @GetMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<List<OrganizationMemberResponse>>> listMembers(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.listMembers(id, CurrentUser.require())));
    }
}
