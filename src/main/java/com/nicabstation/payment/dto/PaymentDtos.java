package com.nicabstation.payment.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record PaymentResponse(
            UUID paymentId,
            UUID orderId,
            BigDecimal amount,
            String currency,
            String status
    ) {
    }

    public record MockWebhookRequest(

            @NotNull
            UUID eventId,

            @NotNull
            UUID paymentId,

            @NotNull
            @Positive
            @Digits(integer = 19, fraction = 2)
            BigDecimal amount,

            @NotBlank
            @Pattern(regexp = "IDR")
            String currency,

            @NotBlank
            @Pattern(regexp = "PAYMENT_SUCCEEDED")
            String eventType

    ) {
    }

    public record WebhookResponse(
            UUID eventId,
            String outcome
    ) {
    }

    public record OrderContext(
            UUID orderId,
            Long buyerId,
            String status,
            int quantity
    ) {
    }

    public record EventReceipt(
            String payloadHash,
            String outcome
    ) {
    }

    public record EncryptedVoucher(
            Long inventoryId,
            Long listingId,
            String encryptedCode,
            String fingerprint
    ) {
    }

    public record VoucherResponse(
            Long inventoryId,
            String code
    ) {
        @Override
        public String toString() {
            return "VoucherResponse[code=REDACTED]";
        }
    }
}