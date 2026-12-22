package com.nicabstation.order.service;

import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.order.dto.OrderDtos;
import com.nicabstation.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('BUYER')")
public class OrderService {

    @Autowired
    OrderRepository orderRepository;

    @Transactional(
            isolation = Isolation.READ_COMMITTED,
            timeout = 15
    )
    public OrderDtos.CheckoutResult checkout(
            String username,
            UUID idempotencyKey,
            OrderDtos.CheckoutRequest request
    ) {

        Long buyerId = requireBuyer(username);

        UUID orderId = UUID.randomUUID();

        boolean created = orderRepository.claimOrder(
                orderId,
                buyerId,
                idempotencyKey
        );

        if (!created) {

            OrderDtos.OrderResponse existing = orderRepository
                    .findByIdempotencyKey(
                            buyerId,
                            idempotencyKey
                    )
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Existing order not found"
                            )
                    );

            if (!Objects.equals(
                    existing.listingId(), request.listingId()
            ) || !Objects.equals(
                    existing.quantity(), request.quantity()
            )) {
                throw new BusinessException(
                        "IDEMPOTENCY_KEY_REUSED",
                        "Idempotency key used with different request",
                        HttpStatus.CONFLICT
                );
            }

            return new OrderDtos.CheckoutResult(existing, false);
        }

        OrderDtos.ListingSnapshot listing = orderRepository
                .findListingForCheckout(
                        request.listingId(),
                        buyerId
                )
                .orElseThrow(() -> new BusinessException(
                        "LISTING_UNAVAILABLE",
                        "Listing is unavailable",
                        HttpStatus.CONFLICT
                ));

        Long orderItemId = orderRepository.createOrderItem(
                orderId,
                listing,
                request.quantity()
        );

        int reserved = orderRepository.reserveInventory(
                listing.listingId(),
                orderItemId,
                request.quantity()
        );

        if (reserved != request.quantity()) {

            throw new BusinessException(
                    "STOCK_UNAVAILABLE",
                    "Insufficient available stock or stock is busy",
                    HttpStatus.CONFLICT
            );
        }

        BigDecimal totalAmount = listing.unitPrice()
                .multiply(
                        BigDecimal.valueOf(request.quantity())
                );

        orderRepository.finalizeOrder(
                orderId,
                totalAmount,
                listing.currency()
        );

        OrderDtos.OrderResponse response = orderRepository
                .findById(orderId, buyerId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Created order not found"
                        )
                );

        return new OrderDtos.CheckoutResult(response, true);
    }

    @Transactional(readOnly = true)
    public OrderDtos.OrderResponse getOrder(
            String username,
            UUID orderId
    ) {
        Long buyerId = requireBuyer(username);

        return orderRepository.findById(orderId, buyerId)
                .orElseThrow(() -> new BusinessException(
                        "ORDER_NOT_FOUND",
                        "Order not found",
                        HttpStatus.NOT_FOUND
                ));
    }

    private Long requireBuyer(String username) {

        return orderRepository.findActiveBuyer(username)
                .orElseThrow(() -> new BusinessException(
                        "BUYER_NOT_ALLOWED",
                        "Buyer is not allowed",
                        HttpStatus.FORBIDDEN
                ));
    }
}