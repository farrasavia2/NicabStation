package com.nicabstation.payment.service;

import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.inventory.service.InventoryCryptoService;
import com.nicabstation.order.repository.OrderRepository;
import com.nicabstation.outbox.repository.OutboxRepository;
import com.nicabstation.payment.dto.PaymentDtos;
import com.nicabstation.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Profile("local")
@RequiredArgsConstructor
public class PaymentService {

    @Autowired
    PaymentRepository paymentRepository;
    @Autowired
    OrderRepository orderRepository;
    @Autowired
    OutboxRepository outboxRepository;
    @Autowired
    InventoryCryptoService cryptoService;

    @PreAuthorize("hasRole('BUYER')")
    @Transactional
    public PaymentDtos.PaymentResponse createPayment(
            String username,
            UUID orderId
    ) {

        Long buyerId = requireBuyer(username);

        paymentRepository.lockOrder(orderId)
                .filter(order ->
                        Objects.equals(order.buyerId(), buyerId)
                )
                .orElseThrow(() -> new BusinessException(
                        "ORDER_NOT_FOUND",
                        "Order not found",
                        HttpStatus.NOT_FOUND
                ));

        var existing = paymentRepository.findByOrder(orderId);

        if (existing.isPresent()) {
            return existing.get();
        }

        int created = paymentRepository.createPayment(
                UUID.randomUUID(),
                orderId
        );

        if (created != 1) {
            throw new BusinessException(
                    "ORDER_NOT_PAYABLE",
                    "Order cannot be paid",
                    HttpStatus.CONFLICT
            );
        }

        return paymentRepository.findByOrder(orderId)
                .orElseThrow();
    }

    @Transactional
    public PaymentDtos.WebhookResponse handleWebhook(
            PaymentDtos.MockWebhookRequest request,
            String payloadHash
    ) {

        PaymentDtos.PaymentResponse initialPayment = paymentRepository
                .findPayment(request.paymentId())
                .orElseThrow(() -> new BusinessException(
                        "PAYMENT_NOT_FOUND",
                        "Payment not found",
                        HttpStatus.NOT_FOUND
                ));

        PaymentDtos.OrderContext order = paymentRepository
                .lockOrder(initialPayment.orderId())
                .orElseThrow();


        PaymentDtos.PaymentResponse payment = paymentRepository
                .findPayment(request.paymentId())
                .orElseThrow();

        if (payment.amount().compareTo(request.amount()) != 0
                || !payment.currency().equals(request.currency())) {

            throw new BusinessException(
                    "PAYMENT_AMOUNT_MISMATCH",
                    "Invalid payment amount or currency",
                    HttpStatus.CONFLICT
            );
        }

        boolean claimed = paymentRepository.claimEvent(
                request.eventId(),
                request.paymentId(),
                payloadHash
        );

        if (!claimed) {

            PaymentDtos.EventReceipt existing = paymentRepository
                    .findEvent(request.eventId());

            if (!existing.payloadHash().equals(payloadHash)) {

                throw new BusinessException(
                        "WEBHOOK_EVENT_CONFLICT",
                        "Event ID used with different payload",
                        HttpStatus.CONFLICT
                );
            }

            return new PaymentDtos.WebhookResponse(
                    request.eventId(),
                    existing.outcome()
            );
        }

        String outcome;

        if ("PAID".equals(payment.status())) {

            outcome = "ALREADY_PAID";

        } else if ("REFUND_REQUIRED".equals(payment.status())) {

            outcome = "REFUND_REQUIRED";

        } else if (paymentRepository.markOrderPaid(
                order.orderId()
        )) {

            int sold = paymentRepository.sellInventory(
                    order.orderId()
            );

            if (sold != order.quantity()) {
                throw new IllegalStateException(
                        "Reserved inventory mismatch"
                );
            }

            paymentRepository.updatePaymentStatus(
                    payment.paymentId(),
                    "PAID"
            );

            outboxRepository.insertPaymentEvent(
                    order.orderId(),
                    "ORDER_PAID"
            );

            outcome = "APPLIED";

        } else {

            if ("PAID".equals(order.status())) {
                throw new IllegalStateException(
                        "Inconsistent payment state"
                );
            }

            if ("PENDING_PAYMENT".equals(order.status())) {

                paymentRepository.expirePendingOrder(
                        order.orderId()
                );

                int released = paymentRepository.releaseInventory(
                        order.orderId()
                );

                if (released != order.quantity()) {
                    throw new IllegalStateException(
                            "Reserved inventory mismatch"
                    );
                }
            }

            paymentRepository.updatePaymentStatus(
                    payment.paymentId(),
                    "REFUND_REQUIRED"
            );

            outboxRepository.insertPaymentEvent(
                    order.orderId(),
                    "PAYMENT_REFUND_REQUIRED"
            );

            outcome = "REFUND_REQUIRED";
        }

        paymentRepository.finishEvent(
                request.eventId(),
                outcome
        );

        return new PaymentDtos.WebhookResponse(
                request.eventId(),
                outcome
        );
    }

    @PreAuthorize("hasRole('BUYER')")
    @Transactional(readOnly = true)
    public List<PaymentDtos.VoucherResponse> getVouchers(
            String username,
            UUID orderId
    ) {

        Long buyerId = requireBuyer(username);

        var order = orderRepository.findById(
                orderId,
                buyerId
        ).orElseThrow(() -> new BusinessException(
                "ORDER_NOT_FOUND",
                "Order not found",
                HttpStatus.NOT_FOUND
        ));

        if (!"PAID".equals(order.status())) {

            throw new BusinessException(
                    "ORDER_NOT_PAID",
                    "Order has not been paid",
                    HttpStatus.CONFLICT
            );
        }

        List<PaymentDtos.EncryptedVoucher> vouchers = paymentRepository
                .findSoldVouchers(orderId, buyerId);

        if (vouchers.size() != order.quantity()) {
            throw new IllegalStateException(
                    "Sold inventory mismatch"
            );
        }

        return vouchers.stream()
                .map(voucher -> new PaymentDtos.VoucherResponse(
                        voucher.inventoryId(),
                        cryptoService.decrypt(
                                voucher.listingId(),
                                voucher.fingerprint(),
                                voucher.encryptedCode()
                        )
                ))
                .toList();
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
