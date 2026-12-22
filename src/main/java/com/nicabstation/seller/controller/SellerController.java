package com.nicabstation.seller.controller;


import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.common.response.PageResponse;
import com.nicabstation.seller.dto.SellerDtos;
import com.nicabstation.seller.service.SellerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/seller")
public class SellerController {

    @Autowired
    SellerService sellerService;

    @PostMapping("/profile")
    public ResponseEntity<ApiResponse<SellerDtos.SellerResponse>> createProfile(
            Authentication authentication,
            @Valid @RequestBody SellerDtos.CreateSellerRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        sellerService.createProfile(
                                authentication.getName(),
                                request
                        ),
                        "Seller profile created successfully"
                ));
    }

    @GetMapping("/profile")
    public ApiResponse<SellerDtos.SellerResponse> getProfile(
            Authentication authentication) {

        return ApiResponse.success(
                sellerService.getProfile(authentication.getName()),
                "Seller profile retrieved successfully"
        );
    }

    @PostMapping("/listings")
    public ResponseEntity<ApiResponse<SellerDtos.ListingResponse>> createListing(
            Authentication authentication,
            @Valid @RequestBody SellerDtos.CreateListingRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        sellerService.createListing(
                                authentication.getName(),
                                request
                        ),
                        "Listing created successfully"
                ));
    }

    @GetMapping("/listings")
    public ApiResponse<PageResponse<SellerDtos.ListingResponse>> getMyListings(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                sellerService.getMyListings(
                        authentication.getName(),
                        page,
                        size
                ),
                "Listings retrieved successfully"
        );
    }

    @PatchMapping("/listings/{id}/price")
    public ApiResponse<SellerDtos.ListingResponse> updatePrice(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody SellerDtos.UpdatePriceRequest request) {

        return ApiResponse.success(
                sellerService.updatePrice(
                        authentication.getName(),
                        id,
                        request
                ),
                "Listing price updated successfully"
        );
    }
}
