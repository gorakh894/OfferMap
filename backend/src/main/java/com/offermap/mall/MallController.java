package com.offermap.mall;

import com.offermap.auth.CurrentUser;
import com.offermap.common.ApiResponse;
import com.offermap.mall.dto.MallDtos.*;
import com.offermap.shop.dto.ShopDtos.ShopResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/malls")
@RequiredArgsConstructor
public class MallController {

    private final MallService mallService;

    @PostMapping
    @PreAuthorize("hasAnyRole('MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<MallResponse>> createMall(@Valid @RequestBody MallRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Mall created and pending verification",
                        mallService.createMall(CurrentUser.require(), request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<MallResponse>>> listMalls() {
        return ResponseEntity.ok(ApiResponse.ok(mallService.listPublicMalls()));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<List<MallResponse>>> listMyMalls() {
        return ResponseEntity.ok(ApiResponse.ok(mallService.listMyMalls(CurrentUser.require())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MallResponse>> getMall(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(mallService.getMall(id, CurrentUser.optional())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<MallResponse>> updateMall(
            @PathVariable String id,
            @Valid @RequestBody MallRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Mall updated",
                mallService.updateMall(id, CurrentUser.require(), request)));
    }

    @PostMapping("/{id}/shops")
    @PreAuthorize("hasAnyRole('MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<ShopResponse>> addStore(
            @PathVariable String id,
            @Valid @RequestBody MallStoreRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Store added to mall",
                        mallService.addStoreToMall(id, CurrentUser.require(), request)));
    }

    @GetMapping("/{id}/shops")
    public ResponseEntity<ApiResponse<List<ShopResponse>>> listMallStores(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(mallService.listMallStores(id, CurrentUser.optional())));
    }

    @PostMapping("/{id}/offers")
    @PreAuthorize("hasAnyRole('MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<MallOfferResponse>> createMallOffer(
            @PathVariable String id,
            @Valid @RequestBody MallOfferRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Mall-wide promotion created",
                        mallService.createMallOffer(id, CurrentUser.require(), request)));
    }

    @GetMapping("/{id}/offers")
    public ResponseEntity<ApiResponse<List<MallOfferResponse>>> listMallOffers(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(mallService.listMallOffers(id, CurrentUser.optional())));
    }
}
