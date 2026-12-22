package com.nicabstation.catalog.repository;

import com.nicabstation.catalog.entity.ProductEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository
        extends JpaRepository<ProductEntity, Long> {

    boolean existsBySku(String sku);

    interface ProductView {

        Long getId();

        Long getCategoryId();

        String getCategoryName();

        String getSku();

        String getName();

        String getDescription();

        String getProductType();

        String getPlatform();

        String getRegion();

        String getStatus();
    }

    String SEARCH_FILTER = """
        FROM products p
        JOIN categories c ON p.category_id = c.id
        WHERE p.status = 'ACTIVE'
          AND c.active = TRUE

          AND (
              :keyword = ''
              OR p.name ILIKE CONCAT('%', :keyword, '%')
              OR p.sku ILIKE CONCAT('%', :keyword, '%')
          )

          AND (
              :categoryId = 0
              OR p.category_id = :categoryId
          )

          AND (
              :type = ''
              OR p.product_type = :type
          )

          AND (
              :platform = ''
              OR p.platform = :platform
          )
        """;

    @Query(
            value = """
            SELECT
                p.id AS id,
                p.category_id AS "categoryId",
                c.name AS "categoryName",
                p.sku AS sku,
                p.name AS name,
                p.description AS description,
                p.product_type AS "productType",
                p.platform AS platform,
                p.region AS region,
                p.status AS status
            """ + SEARCH_FILTER + """
            ORDER BY p.id DESC
            """,
            countQuery = "SELECT COUNT(*) " + SEARCH_FILTER,
            nativeQuery = true
    )
    Page<ProductView> searchProducts(
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("type") String type,
            @Param("platform") String platform,
            Pageable pageable
    );
}
