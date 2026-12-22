package com.nicabstation.seller.entity;

import com.nicabstation.catalog.entity.ProductEntity;
import com.nicabstation.common.entity.BaseEntity;
import com.nicabstation.seller.enums.ListingStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(
        name = "listings",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_listings_seller_product",
                columnNames = {"seller_id", "product_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class ListingEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private SellerEntity seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Column(nullable = false, length = 3)
    private String currency = "IDR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ListingStatus status = ListingStatus.PENDING_APPROVAL;

    @Version
    @Column(nullable = false)
    private Long version;
}
