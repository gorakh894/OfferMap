package com.offermap.offer;

import com.offermap.auth.CurrentUser;
import com.offermap.common.ApiResponse;
import com.offermap.common.PageResponse;
import com.offermap.offer.dto.OfferDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class OfferController {

    private final OfferService offerService;

    @PostMapping({"/shops/{shopId}/offers", "/branches/{shopId}/offers"})
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','BRANCH_MANAGER','MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<OfferResponse>> createOffer(
            @PathVariable String shopId,
            @Valid @RequestBody OfferRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Offer created",
                        offerService.createOffer(shopId, CurrentUser.require(), request)));
    }

    @GetMapping({"/shops/{shopId}/offers", "/branches/{shopId}/offers"})
    public ResponseEntity<ApiResponse<List<OfferResponse>>> getShopOffers(@PathVariable String shopId) {
        return ResponseEntity.ok(ApiResponse.ok(offerService.listOffersForShop(shopId, CurrentUser.optional())));
    }

    @GetMapping("/offers/my")
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','BRANCH_MANAGER','MALL_ADMIN')")
    public ResponseEntity<ApiResponse<List<OfferResponse>>> getMyOffers() {
        return ResponseEntity.ok(ApiResponse.ok(offerService.getMyOffers(CurrentUser.require())));
    }

    @GetMapping("/offers")
    public ResponseEntity<ApiResponse<PageResponse<OfferResponse>>> searchOffers(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) DiscountType discountType,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(offerService.searchOffers(
                city, area, category, discountType, q, sort, page, size, CurrentUser.optional()
        )));
    }

    @GetMapping("/offers/nearby")
    public ResponseEntity<ApiResponse<PageResponse<OfferResponse>>> getNearbyOffers(
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(defaultValue = "5.0") double radius,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) DiscountType discountType,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String area,
            @RequestParam(defaultValue = "nearest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(offerService.getNearbyOffers(
                latitude, longitude, radius, category, discountType, q, city, area, sort, page, size, CurrentUser.optional()
        )));
    }

    @GetMapping("/offers/featured")
    public ResponseEntity<ApiResponse<List<OfferResponse>>> getFeaturedOffers() {
        return ResponseEntity.ok(ApiResponse.ok(offerService.getFeaturedOffers(CurrentUser.optional())));
    }

    @GetMapping("/offers/{id}")
    public ResponseEntity<ApiResponse<OfferResponse>> getOffer(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(offerService.getOffer(id, CurrentUser.optional())));
    }

    @PutMapping("/offers/{id}")
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','BRANCH_MANAGER','MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<OfferResponse>> updateOffer(
            @PathVariable String id,
            @Valid @RequestBody OfferRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Offer updated",
                offerService.updateOffer(id, CurrentUser.require(), request)));
    }

    @PatchMapping("/offers/{id}/status")
    @PreAuthorize("hasAnyRole('INDEPENDENT_RETAILER','BRANCH_MANAGER','MALL_ADMIN','PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<OfferResponse>> updateStatus(
            @PathVariable String id,
            @Valid @RequestBody UpdateOfferStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Offer status updated",
                offerService.updateStatus(id, CurrentUser.require(), request.getStatus())));
    }

    @PostMapping("/offers/{id}/track")
    public ResponseEntity<ApiResponse<Void>> trackEvent(
            @PathVariable String id,
            @Valid @RequestBody TrackOfferEventRequest request
    ) {
        offerService.trackEvent(id, request.getEventType(), CurrentUser.optional());
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
