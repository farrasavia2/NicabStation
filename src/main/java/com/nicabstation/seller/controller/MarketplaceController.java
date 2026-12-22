package com.nicabstation.seller.controller;

import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.common.response.PageResponse;
import com.nicabstation.seller.dto.MarketplaceDtos;
import com.nicabstation.seller.service.MarketplaceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/marketplace")
public class MarketplaceController {

    @Autowired
    MarketplaceService marketplaceService;

    @GetMapping("/offers")
    public ApiResponse<PageResponse<MarketplaceDtos.MarketplaceOfferResponse>> offers(

            @RequestParam(defaultValue = "0") Long productId,

            @RequestParam(defaultValue = "") String keyword,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                marketplaceService.getOffers(
                        productId,
                        keyword,
                        page,
                        size
                ),
                "Marketplace offers retrieved successfully"
        );
    }
}
