package com.nicabstation.seller.controller;

import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.common.response.PageResponse;
import com.nicabstation.seller.dto.MarketplaceDtos;
import com.nicabstation.seller.service.AdminListingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/listings")
public class AdminListingController {

    @Autowired
    AdminListingService adminListingService;

    @GetMapping("/pending")
    public ApiResponse<PageResponse<MarketplaceDtos.ModerationListingResponse>> pending(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                adminListingService.getPendingListings(
                        authentication.getName(),
                        page,
                        size
                ),
                "Pending listings retrieved successfully"
        );
    }

    @PostMapping("/{id}/review")
    public ApiResponse<MarketplaceDtos.ModerationListingResponse> review(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody MarketplaceDtos.ReviewListingRequest request) {

        return ApiResponse.success(
                adminListingService.reviewListing(
                        authentication.getName(),
                        id,
                        request
                ),
                "Listing reviewed successfully"
        );
    }
}