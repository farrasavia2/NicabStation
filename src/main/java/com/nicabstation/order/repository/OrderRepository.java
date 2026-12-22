package com.nicabstation.order.repository;

import com.nicabstation.order.dto.OrderDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OrderRepository {

    @Autowired
    JdbcTemplate jdbcTemplate;

    private static final String ORDER_RESPONSE_SQL = """
            SELECT
                o.id,
                oi.listing_id,
                oi.product_name,
                oi.quantity,
                oi.unit_price,
                o.total_amount,
                o.currency,
                o.status,
                o.expires_at,
                o.created_at
            FROM orders o
            JOIN order_items oi ON oi.order_id = o.id
            """;

    private static final RowMapper<OrderDtos.OrderResponse> ORDER_MAPPER =
            (rs, rowNum) -> new OrderDtos.OrderResponse(
                    rs.getObject("id", UUID.class),
                    rs.getLong("listing_id"),
                    rs.getString("product_name"),
                    rs.getInt("quantity"),
                    rs.getBigDecimal("unit_price"),
                    rs.getBigDecimal("total_amount"),
                    rs.getString("currency"),
                    rs.getString("status"),
                    rs.getObject(
                            "expires_at", OffsetDateTime.class
                    ).toInstant(),
                    rs.getObject(
                            "created_at", OffsetDateTime.class
                    ).toInstant()
            );

    public Optional<Long> findActiveBuyer(String username) {

        return jdbcTemplate.queryForList("""
                SELECT u.id
                FROM users u
                WHERE u.username = ?
                  AND u.status = 'ACTIVE'
                  AND EXISTS (
                      SELECT 1
                      FROM user_roles ur
                      JOIN roles r ON r.id = ur.role_id
                      WHERE ur.user_id = u.id
                        AND r.name = 'BUYER'
                  )
                """,
                Long.class,
                username
        ).stream().findFirst();
    }

    public boolean claimOrder(
            UUID orderId,
            Long buyerId,
            UUID idempotencyKey
    ) {
        return !jdbcTemplate.queryForList("""
                INSERT INTO orders (
                    id,
                    buyer_id,
                    idempotency_key
                )
                VALUES (?, ?, ?)
                ON CONFLICT (buyer_id, idempotency_key)
                DO NOTHING
                RETURNING id
                """,
                UUID.class,
                orderId,
                buyerId,
                idempotencyKey
        ).isEmpty();
    }

    public Optional<OrderDtos.OrderResponse> findByIdempotencyKey(
            Long buyerId,
            UUID idempotencyKey
    ) {
        return jdbcTemplate.query(
                ORDER_RESPONSE_SQL + """
                    WHERE o.buyer_id = ?
                      AND o.idempotency_key = ?
                    """,
                ORDER_MAPPER,
                buyerId,
                idempotencyKey
        ).stream().findFirst();
    }

    public Optional<OrderDtos.ListingSnapshot> findListingForCheckout(
            Long listingId,
            Long buyerId
    ) {
        return jdbcTemplate.query("""
                SELECT
                    l.id,
                    p.name AS product_name,
                    l.price,
                    l.currency
                FROM listings l
                JOIN sellers s ON s.id = l.seller_id
                JOIN products p ON p.id = l.product_id
                JOIN categories c ON c.id = p.category_id
                JOIN users u ON u.id = s.user_id

                WHERE l.id = ?
                  AND l.status = 'ACTIVE'
                  AND s.status = 'ACTIVE'
                  AND p.status = 'ACTIVE'
                  AND c.active = TRUE
                  AND u.status = 'ACTIVE'
                  AND s.user_id <> ?
                  AND EXISTS (
                      SELECT 1
                      FROM user_roles ur
                      JOIN roles r ON r.id = ur.role_id
                      WHERE ur.user_id = u.id
                        AND r.name = 'SELLER'
                  )
                FOR SHARE OF l
                """,
                (rs, rowNum) -> new OrderDtos.ListingSnapshot(
                        rs.getLong("id"),
                        rs.getString("product_name"),
                        rs.getBigDecimal("price"),
                        rs.getString("currency")
                ),
                listingId,
                buyerId
        ).stream().findFirst();
    }

    public Long createOrderItem(
            UUID orderId,
            OrderDtos.ListingSnapshot listing,
            Integer quantity
    ) {

        return jdbcTemplate.queryForObject("""
                INSERT INTO order_items (
                    order_id,
                    listing_id,
                    product_name,
                    quantity,
                    unit_price
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                orderId,
                listing.listingId(),
                listing.productName(),
                quantity,
                listing.unitPrice()
        );
    }

    public int reserveInventory(
            Long listingId,
            Long orderItemId,
            Integer quantity
    ) {

        return jdbcTemplate.update("""
                WITH picked AS (
                    SELECT id
                    FROM inventory_units
                    WHERE listing_id = ?
                      AND status = 'AVAILABLE'
                    ORDER BY id
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE inventory_units i
                SET status = 'RESERVED',
                    order_item_id = ?,
                    updated_at = clock_timestamp()
                FROM picked
                WHERE i.id = picked.id
                """,
                listingId,
                quantity,
                orderItemId
        );
    }

    public void finalizeOrder(
            UUID orderId,
            BigDecimal totalAmount,
            String currency
    ) {
        jdbcTemplate.update("""
                UPDATE orders
                SET total_amount = ?,
                    currency = ?,
                    expires_at =
                        clock_timestamp() + INTERVAL '15 minutes',
                    updated_at = clock_timestamp()
                WHERE id = ?
                """,
                totalAmount,
                currency,
                orderId
        );
    }

    public Optional<OrderDtos.OrderResponse> findById(
            UUID orderId,
            Long buyerId
    ) {
        return jdbcTemplate.query(
                ORDER_RESPONSE_SQL + """
                    WHERE o.id = ?
                      AND o.buyer_id = ?
                    """,
                ORDER_MAPPER,
                orderId,
                buyerId
        ).stream().findFirst();
    }

    @Transactional
    public int expireOrders() {

        return jdbcTemplate.update("""
                WITH candidates AS (
                    SELECT id
                    FROM orders
                    WHERE status = 'PENDING_PAYMENT'
                      AND expires_at <= clock_timestamp()
                    ORDER BY expires_at, id
                    LIMIT 100
                    FOR UPDATE SKIP LOCKED
                ),
                expired AS (
                    UPDATE orders o
                    SET status = 'EXPIRED',
                        updated_at = clock_timestamp()
                    FROM candidates c
                    WHERE o.id = c.id
                    RETURNING o.id
                )
                UPDATE inventory_units i
                SET status = 'AVAILABLE',
                    order_item_id = NULL,
                    updated_at = clock_timestamp()
                FROM order_items oi
                JOIN expired e ON e.id = oi.order_id
                WHERE i.order_item_id = oi.id
                  AND i.status = 'RESERVED'
                """);
    }
}
