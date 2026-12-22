package com.nicabstation.order.controller;

import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.order.dto.OrderDtos;
import com.nicabstation.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/buyer/orders")
public class OrderController {

    @Autowired
    OrderService orderService;

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> checkout(

            @RequestHeader("Idempotency-Key")
            UUID idempotencyKey,

            @Valid @RequestBody
            OrderDtos.CheckoutRequest request,

            Authentication authentication
    ) {

        OrderDtos.CheckoutResult result = orderService.checkout(
                authentication.getName(),
                idempotencyKey,
                request
        );

        return ResponseEntity.status(
                result.created()
                        ? HttpStatus.CREATED
                        : HttpStatus.OK
        ).body(
                ApiResponse.success(
                        result.order(),
                        result.created()
                                ? "Checkout successful"
                                : "Existing order retrieved"
                )
        );
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderDtos.OrderResponse> getOrder(
            @PathVariable UUID orderId,
            Authentication authentication
    ) {

        return ApiResponse.success(
                orderService.getOrder(
                        authentication.getName(),
                        orderId
                ),
                "Order retrieved successfully"
        );
    }
}