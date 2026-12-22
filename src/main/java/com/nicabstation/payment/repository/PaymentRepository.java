package com.nicabstation.payment.repository;

import com.nicabstation.payment.dto.PaymentDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PaymentRepository {

    @Autowired
    JdbcTemplate jdbcTemplate;

    private static final String PAYMENT_SQL = """
            SELECT id, order_id, amount, currency, status
            FROM payments
            """;

    private static final RowMapper<PaymentDtos.PaymentResponse> PAYMENT_MAPPER =
            (rs, rowNum) -> new PaymentDtos.PaymentResponse(
                    rs.getObject("id", UUID.class),
                    rs.getObject("order_id", UUID.class),
                    rs.getBigDecimal("amount"),
                    rs.getString("currency"),
                    rs.getString("status")
            );

    public Optional<PaymentDtos.OrderContext> lockOrder(UUID orderId) {

        return jdbcTemplate.query("""
                SELECT
                    o.id,
                    o.buyer_id,
                    o.status,
                    oi.quantity
                FROM orders o
                JOIN order_items oi ON oi.order_id = o.id
                WHERE o.id = ?
                FOR UPDATE OF o
                """,
                (rs, rowNum) -> new PaymentDtos.OrderContext(
                        rs.getObject("id", UUID.class),
                        rs.getLong("buyer_id"),
                        rs.getString("status"),
                        rs.getInt("quantity")
                ),
                orderId
        ).stream().findFirst();
    }

    public int createPayment(UUID paymentId, UUID orderId) {

        return jdbcTemplate.update("""
                INSERT INTO payments (
                    id,
                    order_id,
                    amount,
                    currency
                )
                SELECT
                    ?,
                    id,
                    total_amount,
                    currency
                FROM orders
                WHERE id = ?
                  AND status = 'PENDING_PAYMENT'
                  AND expires_at > clock_timestamp()
                ON CONFLICT (order_id) DO NOTHING
                """,
                paymentId,
                orderId
        );
    }

    public Optional<PaymentDtos.PaymentResponse> findPayment(
            UUID paymentId
    ) {
        return jdbcTemplate.query(
                PAYMENT_SQL + " WHERE id = ?",
                PAYMENT_MAPPER,
                paymentId
        ).stream().findFirst();
    }

    public Optional<PaymentDtos.PaymentResponse> findByOrder(
            UUID orderId
    ) {
        return jdbcTemplate.query(
                PAYMENT_SQL + " WHERE order_id = ?",
                PAYMENT_MAPPER,
                orderId
        ).stream().findFirst();
    }

    public boolean claimEvent(
            UUID eventId,
            UUID paymentId,
            String payloadHash
    ) {
        return jdbcTemplate.update("""
                INSERT INTO payment_webhook_events (
                    event_id,
                    payment_id,
                    payload_hash
                )
                VALUES (?, ?, ?)
                ON CONFLICT (event_id) DO NOTHING
                """,
                eventId,
                paymentId,
                payloadHash
        ) == 1;
    }

    public PaymentDtos.EventReceipt findEvent(UUID eventId) {

        return jdbcTemplate.queryForObject("""
                SELECT payload_hash, outcome
                FROM payment_webhook_events
                WHERE event_id = ?
                """,
                (rs, rowNum) -> new PaymentDtos.EventReceipt(
                        rs.getString("payload_hash"),
                        rs.getString("outcome")
                ),
                eventId
        );
    }

    public void finishEvent(UUID eventId, String outcome) {

        jdbcTemplate.update("""
                UPDATE payment_webhook_events
                SET outcome = ?
                WHERE event_id = ?
                """,
                outcome,
                eventId
        );
    }

    public boolean markOrderPaid(UUID orderId) {

        return jdbcTemplate.update("""
                UPDATE orders
                SET status = 'PAID',
                    paid_at = clock_timestamp(),
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND status = 'PENDING_PAYMENT'
                  AND expires_at > clock_timestamp()
                """,
                orderId
        ) == 1;
    }

    public int sellInventory(UUID orderId) {

        return jdbcTemplate.update("""
                UPDATE inventory_units
                SET status = 'SOLD',
                    updated_at = clock_timestamp()
                WHERE status = 'RESERVED'
                  AND order_item_id IN (
                      SELECT id
                      FROM order_items
                      WHERE order_id = ?
                  )
                """,
                orderId
        );
    }

    public void updatePaymentStatus(
            UUID paymentId,
            String status
    ) {

        int updated = jdbcTemplate.update("""
                UPDATE payments
                SET status = ?,
                    paid_at = clock_timestamp(),
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND status = 'PENDING'
                """,
                status,
                paymentId
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Payment state transition failed"
            );
        }
    }

    public void expirePendingOrder(UUID orderId) {

        jdbcTemplate.update("""
                UPDATE orders
                SET status = 'EXPIRED',
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND status = 'PENDING_PAYMENT'
                """,
                orderId
        );
    }

    public int releaseInventory(UUID orderId) {

        return jdbcTemplate.update("""
                UPDATE inventory_units
                SET status = 'AVAILABLE',
                    order_item_id = NULL,
                    updated_at = clock_timestamp()
                WHERE status = 'RESERVED'
                  AND order_item_id IN (
                      SELECT id
                      FROM order_items
                      WHERE order_id = ?
                  )
                """,
                orderId
        );
    }

    public List<PaymentDtos.EncryptedVoucher> findSoldVouchers(
            UUID orderId,
            Long buyerId
    ) {
        return jdbcTemplate.query("""
                SELECT
                    i.id,
                    i.listing_id,
                    i.encrypted_code,
                    i.code_fingerprint
                FROM inventory_units i
                JOIN order_items oi ON oi.id = i.order_item_id
                JOIN orders o ON o.id = oi.order_id
                WHERE o.id = ?
                  AND o.buyer_id = ?
                  AND o.status = 'PAID'
                  AND i.status = 'SOLD'
                ORDER BY i.id
                """,
                (rs, rowNum) -> new PaymentDtos.EncryptedVoucher(
                        rs.getLong("id"),
                        rs.getLong("listing_id"),
                        rs.getString("encrypted_code"),
                        rs.getString("code_fingerprint")
                ),
                orderId,
                buyerId
        );
    }
}
