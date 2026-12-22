package com.nicabstation.notification.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;


@RestController
@RequestMapping("/internal/events")
public class NotificationController {

    private final JdbcTemplate jdbcTemplate;
    private final String internalKey;

    public NotificationController(
            JdbcTemplate jdbcTemplate,
            @Value("${notification.internal-key}")
            String internalKey
    ) {

        if (internalKey.length() < 32) {
            throw new IllegalArgumentException(
                    "Internal service key is too short"
            );
        }

        this.jdbcTemplate = jdbcTemplate;
        this.internalKey = internalKey;
    }

    public record OrderPaidEvent(

            @NotNull
            UUID eventId,

            @NotNull
            UUID orderId,

            @NotNull
            @Positive
            Long buyerId

    ) {
    }

    @PostMapping("/order-paid")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void orderPaid(

            @RequestHeader(
                    value = "X-Internal-Key",
                    defaultValue = ""
            )
            String receivedKey,

            @Valid @RequestBody
            OrderPaidEvent event
    ) {

        if (!MessageDigest.isEqual(
                internalKey.getBytes(
                        StandardCharsets.UTF_8
                ),
                receivedKey.getBytes(
                        StandardCharsets.UTF_8
                )
        )) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED
            );
        }

        int inserted = jdbcTemplate.update("""
                INSERT INTO notifications (
                    event_id,
                    order_id,
                    buyer_id,
                    notification_type,
                    title,
                    message
                )
                VALUES (
                    ?, ?, ?,
                    'ORDER_PAID',
                    'Payment Successful',
                    'Your digital purchase is ready.'
                )
                ON CONFLICT (event_id) DO NOTHING
                """,
                event.eventId(),
                event.orderId(),
                event.buyerId()
        );

        if (inserted == 0) {

            Boolean sameEvent = jdbcTemplate.queryForObject("""
                    SELECT EXISTS (
                        SELECT 1
                        FROM notifications
                        WHERE event_id = ?
                          AND order_id = ?
                          AND buyer_id = ?
                    )
                    """,
                    Boolean.class,
                    event.eventId(),
                    event.orderId(),
                    event.buyerId()
            );

            if (!Boolean.TRUE.equals(sameEvent)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT
                );
            }
        }
    }
}
