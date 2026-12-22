package com.nicabstation.seller.repository;

import com.nicabstation.seller.enums.ReviewDecision;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public class ListingReviewRepository {

    @Autowired
    JdbcTemplate jdbcTemplate;

    public void insertReview(
            Long listingId,
            Long reviewerId,
            ReviewDecision decision,
            String reason,
            BigDecimal reviewedPrice,
            Long listingVersion) {

        jdbcTemplate.update("""
            INSERT INTO listing_reviews (
                listing_id,
                reviewer_id,
                decision,
                reason,
                reviewed_price,
                listing_version
            )
            VALUES (?, ?, ?, ?, ?, ?)
            """,
                listingId,
                reviewerId,
                decision.name(),
                reason,
                reviewedPrice,
                listingVersion
        );
    }
}
