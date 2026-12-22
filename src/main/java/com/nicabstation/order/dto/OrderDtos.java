package com.nicabstation.order.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record CheckoutRequest(

            @NotNull
            @Positive
            Long listingId,

            @NotNull
            @Min(1)
            @Max(10)
            Integer quantity

    ) {
    }

    public record ListingSnapshot(
            Long listingId,
            String productName,
            BigDecimal unitPrice,
            String currency
    ) {
    }

    public record OrderResponse(
            UUID orderId,
            Long listingId,
            String productName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal totalAmount,
            String currency,
            String status,
            Instant expiresAt,
            Instant createdAt
    ) {
    }

    public record CheckoutResult(
            OrderResponse order,
            boolean created
    ) {
    }
}