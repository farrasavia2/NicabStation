package com.nicabstation.payment.controller;

import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.payment.dto.PaymentDtos;
import com.nicabstation.payment.service.PaymentService;
import com.nicabstation.payment.service.WebhookSignatureService;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

@RestController
@Profile("local")
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class PaymentController {

    @Autowired
    PaymentService paymentService;
    @Autowired
    WebhookSignatureService signatureService;
    @Autowired
    JsonMapper jsonMapper;
    @Autowired
    Validator validator;

    @PostMapping("/buyer/orders/{orderId}/payment")
    public ApiResponse<PaymentDtos.PaymentResponse> createPayment(
            @PathVariable UUID orderId,
            Authentication authentication
    ) {

        return ApiResponse.success(
                paymentService.createPayment(
                        authentication.getName(),
                        orderId
                ),
                "Payment retrieved successfully"
        );
    }

    @PostMapping(
            value = "/payments/mock/webhook",
            consumes = "application/json"
    )
    public ApiResponse<PaymentDtos.WebhookResponse> webhook(

            @RequestHeader("X-Timestamp")
            String timestamp,

            @RequestHeader("X-Signature")
            String signature,

            @RequestBody
            byte[] rawBody

    ) {

        if (rawBody.length > 4096) {
            throw new BusinessException(
                    "PAYLOAD_TOO_LARGE",
                    "Webhook payload too large",
                    HttpStatus.PAYLOAD_TOO_LARGE
            );
        }

        String payloadHash = signatureService.verify(
                timestamp,
                signature,
                rawBody
        );

        PaymentDtos.MockWebhookRequest request;

        try {
            request = jsonMapper.readValue(
                    rawBody,
                    PaymentDtos.MockWebhookRequest.class
            );

        } catch (Exception e) {

            throw new BusinessException(
                    "INVALID_WEBHOOK_PAYLOAD",
                    "Invalid webhook payload",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request == null ||
                !validator.validate(request).isEmpty()) {

            throw new BusinessException(
                    "INVALID_WEBHOOK_PAYLOAD",
                    "Invalid webhook payload",
                    HttpStatus.BAD_REQUEST
            );
        }

        return ApiResponse.success(
                paymentService.handleWebhook(
                        request,
                        payloadHash
                ),
                "Webhook processed successfully"
        );
    }

    @GetMapping("/buyer/orders/{orderId}/vouchers")
    public ResponseEntity<ApiResponse<List<PaymentDtos.VoucherResponse>>>
    getVouchers(
            @PathVariable UUID orderId,
            Authentication authentication
    ) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                paymentService.getVouchers(
                                        authentication.getName(),
                                        orderId
                                ),
                                "Vouchers retrieved successfully"
                        )
                );
    }
}
