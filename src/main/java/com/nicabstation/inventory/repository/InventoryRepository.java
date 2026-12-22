package com.nicabstation.inventory.repository;

import com.nicabstation.inventory.dto.InventoryDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class InventoryRepository {

        @Autowired
        JdbcTemplate jdbcTemplate;

        private static final String OWNED_LISTING_SQL = """
            SELECT l.product_id
            FROM listings l
            JOIN sellers s ON s.id = l.seller_id
            JOIN users u ON u.id = s.user_id
            WHERE l.id = ?
              AND u.username = ?
              AND u.status = 'ACTIVE'
              AND s.status = 'ACTIVE'
              AND EXISTS (
                  SELECT 1
                  FROM user_roles ur
                  JOIN roles r ON r.id = ur.role_id
                  WHERE ur.user_id = u.id
                    AND r.name = 'SELLER'
              )
            """;

        public Optional<Long> findOwnedProduct(
                Long listingId,
                String username
        ) {
            return jdbcTemplate.queryForList(
                    OWNED_LISTING_SQL,
                    Long.class,
                    listingId,
                    username
            ).stream().findFirst();
        }

        public Optional<Long> lockOwnedProduct(
                Long listingId,
                String username
        ) {
            return jdbcTemplate.queryForList(
                    OWNED_LISTING_SQL + """
                    AND l.status IN ('ACTIVE', 'PENDING_APPROVAL')
                    FOR UPDATE OF l
                    """,
                    Long.class,
                    listingId,
                    username
            ).stream().findFirst();
        }

        public void batchInsert(List<Object[]> rows) {

            jdbcTemplate.batchUpdate("""
                INSERT INTO inventory_units (
                    listing_id,
                    encrypted_code,
                    code_fingerprint
                )
                VALUES (?, ?, ?)
                """, rows);
        }

        public InventoryDtos.StockSummaryResponse getStockSummary(
                Long listingId
        ) {
            return jdbcTemplate.queryForObject("""
                SELECT
                    COUNT(*) AS total,

                    COUNT(*) FILTER (
                        WHERE status = 'AVAILABLE'
                    ) AS available,

                    COUNT(*) FILTER (
                        WHERE status = 'RESERVED'
                    ) AS reserved,

                    COUNT(*) FILTER (
                        WHERE status = 'SOLD'
                    ) AS sold,

                    COUNT(*) FILTER (
                        WHERE status = 'DISABLED'
                    ) AS disabled

                FROM inventory_units
                WHERE listing_id = ?
                """,
                    (rs, rowNum) -> new InventoryDtos.StockSummaryResponse(
                            listingId,
                            rs.getLong("total"),
                            rs.getLong("available"),
                            rs.getLong("reserved"),
                            rs.getLong("sold"),
                            rs.getLong("disabled")
                    ),
                    listingId
            );
        }
}

