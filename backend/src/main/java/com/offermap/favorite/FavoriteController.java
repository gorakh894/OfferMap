package com.offermap.favorite;

import com.offermap.auth.CurrentUser;
import com.offermap.common.ApiResponse;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.offer.Offer;
import com.offermap.offer.OfferRepository;
import com.offermap.offer.OfferService;
import com.offermap.offer.dto.OfferDtos.OfferResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteRepository favoriteRepository;
    private final OfferRepository offerRepository;
    private final OfferService offerService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<OfferResponse>> addFavorite(@Valid @RequestBody FavoriteRequest request) {
        String userId = CurrentUser.require().getId();
        Offer offer = offerRepository.findById(request.getOfferId())
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));

        if (!favoriteRepository.existsByUserIdAndOfferId(userId, offer.getId())) {
            favoriteRepository.save(Favorite.builder()
                    .userId(userId)
                    .offerId(offer.getId())
                    .createdAt(Instant.now())
                    .build());
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Saved to favorites", offerService.enrichResponse(offer, true, null)));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<OfferResponse>>> listFavorites() {
        String userId = CurrentUser.require().getId();
        List<Favorite> favorites = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
        if (favorites.isEmpty()) {
            return ResponseEntity.ok(ApiResponse.ok(List.of()));
        }
        List<String> offerIds = favorites.stream().map(Favorite::getOfferId).toList();
        Map<String, Offer> offerMap = offerRepository.findAllById(offerIds).stream()
                .collect(Collectors.toMap(Offer::getId, Function.identity(), (a, b) -> a));
        List<Offer> ordered = favorites.stream()
                .map(f -> offerMap.get(f.getOfferId()))
                .filter(Objects::nonNull)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(offerService.enrichList(ordered, offerMap.keySet())));
    }

    @DeleteMapping("/{offerId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> removeFavorite(@PathVariable String offerId) {
        String userId = CurrentUser.require().getId();
        favoriteRepository.deleteByUserIdAndOfferId(userId, offerId);
        return ResponseEntity.ok(ApiResponse.ok("Removed from favorites", null));
    }

    @Data
    public static class FavoriteRequest {
        @NotBlank
        private String offerId;
    }
}
