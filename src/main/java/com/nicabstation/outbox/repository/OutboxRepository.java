package com.nicabstation.outbox.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OutboxRepository {

    @Autowired
    JdbcTemplate jdbcTemplate;

    public void insertPaymentEvent(
            UUID orderId,
            String eventType
    ) {

        jdbcTemplate.update("""
                INSERT INTO outbox_events (
                    id,
                    aggregate_type,
                    aggregate_id,
                    event_type,
                    payload
                )
                SELECT
                    ?,
                    'ORDER',
                    o.id,
                    ?,
                    jsonb_build_object(
                        'orderId', o.id,
                        'buyerId', o.buyer_id,
                        'paymentId', p.id,
                        'amount', p.amount,
                        'currency', p.currency
                    )
                FROM orders o
                JOIN payments p ON p.order_id = o.id
                WHERE o.id = ?
                """,
                UUID.randomUUID(),
                eventType,
                orderId
        );
    }
}
