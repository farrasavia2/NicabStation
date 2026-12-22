package com.nicabstation.seller.dto;

import com.nicabstation.seller.enums.ReviewDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class MarketplaceDtos {

    private MarketplaceDtos() {}

    public record ReviewListingRequest(

            @NotNull
            ReviewDecision decision,

            @NotNull
            @PositiveOrZero
            Long expectedVersion,

            @Size(max = 500)
            String reason

    ) {}

    public record ModerationListingResponse(
            Long listingId,
            Long sellerId,
            String sellerName,
            Long productId,
            String productName,
            BigDecimal price,
            String status,
            Long version
    ) {}

    public record MarketplaceOfferResponse(
            Long listingId,
            Long sellerId,
            String sellerName,
            Long productId,
            String productName,
            String sku,
            BigDecimal price,
            String currency,
            Long priceRank,
            Long sellerCount,
            BigDecimal lowestPrice,
            BigDecimal highestPrice,
            BigDecimal averagePrice,
            BigDecimal differenceFromLowest,
            Long availableStock
    ) {}
}
