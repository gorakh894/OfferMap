package com.offermap.branch;

import com.offermap.auth.CurrentUser;
import com.offermap.branch.dto.BranchDtos.*;
import com.offermap.common.ApiResponse;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import com.offermap.shop.dto.ShopDtos.UpdateShopRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/branches")
@RequiredArgsConstructor
public class BranchController {

    private final BranchService branchService;

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','BRANCH_MANAGER')")
    public ResponseEntity<ApiResponse<List<ShopResponse>>> myBranches() {
        return ResponseEntity.ok(ApiResponse.ok(branchService.getMyBranches(CurrentUser.require())));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','BRANCH_MANAGER','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<ShopResponse>> getBranch(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(branchService.getBranch(id, CurrentUser.require())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<ShopResponse>> updateBranch(
            @PathVariable String id,
            @Valid @RequestBody UpdateShopRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Branch updated",
                branchService.updateBranch(id, CurrentUser.require(), request)));
    }

    @PostMapping("/{id}/managers")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<BranchStaffResponse>> assignManager(
            @PathVariable String id,
            @Valid @RequestBody AssignBranchManagerRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Branch manager assigned",
                        branchService.assignManager(id, CurrentUser.require(), request)));
    }

    @GetMapping("/{id}/managers")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<List<BranchStaffResponse>>> listManagers(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(branchService.listBranchManagers(id, CurrentUser.require())));
    }

    @DeleteMapping("/{id}/managers/{staffId}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> removeManager(@PathVariable String id, @PathVariable String staffId) {
        branchService.removeBranchManager(id, staffId, CurrentUser.require());
        return ResponseEntity.ok(ApiResponse.ok("Branch manager removed", null));
    }

    @PostMapping("/invitations/accept")
    public ResponseEntity<ApiResponse<BranchStaffResponse>> acceptInvitation(@Valid @RequestBody AcceptInvitationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Invitation accepted",
                branchService.acceptInvitation(request, CurrentUser.optional())));
    }
}
