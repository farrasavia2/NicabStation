package com.nicabstation.seller.repository;

import com.nicabstation.seller.entity.ListingEntity;
import com.nicabstation.seller.enums.ListingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface ListingRepository
        extends JpaRepository<ListingEntity, Long> {

    boolean existsBySeller_IdAndProduct_Id(
            Long sellerId,
            Long productId
    );

    Optional<ListingEntity> findByIdAndSeller_Id(
            Long id,
            Long sellerId
    );

    @EntityGraph(attributePaths = {"product"})
    Page<ListingEntity> findAllBySeller_Id(
            Long sellerId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"seller", "product"})
    Page<ListingEntity> findAllByStatus(
            ListingStatus status,
            Pageable pageable
    );

    interface MarketplaceOfferView {

        Long getListingId();

        Long getSellerId();

        String getSellerName();

        Long getProductId();

        String getProductName();

        String getSku();

        BigDecimal getPrice();

        String getCurrency();

        Long getPriceRank();

        Long getSellerCount();

        BigDecimal getLowestPrice();

        BigDecimal getHighestPrice();

        BigDecimal getAveragePrice();

        BigDecimal getDifferenceFromLowest();

        Long getAvailableStock();
    }

    String MARKETPLACE_FILTER = """
    FROM listings l

    JOIN sellers s
        ON s.id = l.seller_id

    JOIN products p
        ON p.id = l.product_id

    JOIN categories c
        ON c.id = p.category_id

    JOIN users u
        ON u.id = s.user_id
    
    JOIN (
      SELECT
      listing_id,
      COUNT(*) AS available_stock
      FROM inventory_units
      WHERE status = 'AVAILABLE'
      GROUP BY listing_id
      ) inv ON inv.listing_id = l.id

    WHERE l.status = 'ACTIVE'
      AND s.status = 'ACTIVE'
      AND p.status = 'ACTIVE'
      AND c.active = TRUE
      AND u.status = 'ACTIVE'

      AND EXISTS (
          SELECT 1
          FROM user_roles ur
          JOIN roles r ON r.id = ur.role_id
          WHERE ur.user_id = u.id
            AND r.name = 'SELLER'
      )

      AND (
          :productId = 0
          OR l.product_id = :productId
      )

      AND (
          :keyword = ''
          OR p.name ILIKE CONCAT('%', :keyword, '%')
          OR p.sku ILIKE CONCAT('%', :keyword, '%')
      )
    """;

    @Query(
            value = """
        WITH eligible_offers AS (

            SELECT
                l.id AS listing_id,
                s.id AS seller_id,
                s.store_name AS seller_name,
                p.id AS product_id,
                p.name AS product_name,
                p.sku,
                l.price,
                l.currency,
                inv.available_stock
        """ + MARKETPLACE_FILTER + """
        )

        SELECT
            listing_id AS "listingId",
            seller_id AS "sellerId",
            seller_name AS "sellerName",
            product_id AS "productId",
            product_name AS "productName",
            available_stock AS "availableStock",
            sku,
            price,
            currency,

            DENSE_RANK() OVER (
                PARTITION BY product_id
                ORDER BY price ASC
            ) AS "priceRank",

            COUNT(*) OVER (
                PARTITION BY product_id
            ) AS "sellerCount",

            MIN(price) OVER (
                PARTITION BY product_id
            ) AS "lowestPrice",

            MAX(price) OVER (
                PARTITION BY product_id
            ) AS "highestPrice",

            ROUND(
                AVG(price) OVER (
                    PARTITION BY product_id
                ), 2
            ) AS "averagePrice",

            price - MIN(price) OVER (
                PARTITION BY product_id
            ) AS "differenceFromLowest"

        FROM eligible_offers

        ORDER BY price ASC, listing_id ASC
        """,
            countQuery = "SELECT COUNT(*) " + MARKETPLACE_FILTER,
            nativeQuery = true
    )
    Page<MarketplaceOfferView> findMarketplaceOffers(
            @Param("productId") Long productId,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
