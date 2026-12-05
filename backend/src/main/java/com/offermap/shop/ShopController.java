package com.offermap.shop;

import com.offermap.auth.CurrentUser;
import com.offermap.common.ApiResponse;
import com.offermap.common.PageResponse;
import com.offermap.shop.dto.ShopDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/shops")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    @PostMapping
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<ShopResponse>> createShop(@Valid @RequestBody CreateShopRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Shop registered and pending verification",
                        shopService.createShop(CurrentUser.require(), request)));
    }

    @GetMapping("/nearby")
    public ResponseEntity<ApiResponse<PageResponse<ShopResponse>>> getNearbyShops(
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(defaultValue = "5.0") double radius,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String area,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(shopService.getNearbyShops(
                latitude, longitude, radius, city, area, page, size
        )));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','BRANCH_MANAGER','MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<List<ShopResponse>>> getMyShops() {
        return ResponseEntity.ok(ApiResponse.ok(shopService.getMyShops(CurrentUser.require())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShopResponse>> getShop(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(shopService.getShop(id, CurrentUser.optional())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','ORGANIZATION_ADMIN','MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<ShopResponse>> updateShop(
            @PathVariable String id,
            @Valid @RequestBody UpdateShopRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Shop updated",
                shopService.updateShop(id, CurrentUser.require(), request)));
    }

    @PostMapping("/{id}/submit-verification")
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','ORGANIZATION_ADMIN','MALL_ADMIN')")
    public ResponseEntity<ApiResponse<ShopResponse>> submitVerification(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Verification request submitted",
                shopService.submitForVerification(id, CurrentUser.require())));
    }
}
