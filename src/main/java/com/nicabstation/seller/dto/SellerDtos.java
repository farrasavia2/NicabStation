package com.nicabstation.seller.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public final class SellerDtos {

    private SellerDtos() {}

    public record CreateSellerRequest(

            @NotBlank
            @Size(max = 150)
            String storeName,

            @NotBlank
            @Size(max = 100)
            @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$")
            String slug,

            @NotBlank
            @Size(max = 2000)
            String description

    ) {}

    public record SellerResponse(
            Long id,
            Long userId,
            String storeName,
            String slug,
            String description,
            String status
    ) {}

    public record CreateListingRequest(

            @NotNull
            @Positive
            Long productId,

            @NotNull
            @DecimalMin("0.01")
            @Digits(integer = 17, fraction = 2)
            BigDecimal price

    ) {}

    public record UpdatePriceRequest(

            @NotNull
            @DecimalMin("0.01")
            @Digits(integer = 17, fraction = 2)
            BigDecimal price

    ) {}

    public record ListingResponse(
            Long id,
            Long sellerId,
            Long productId,
            String productName,
            BigDecimal price,
            String currency,
            String status
    ) {}
}