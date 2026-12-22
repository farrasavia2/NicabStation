package com.nicabstation.seller.repository;

import com.nicabstation.seller.entity.SellerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SellerRepository
        extends JpaRepository<SellerEntity, Long> {

    Optional<SellerEntity> findByUser_Id(Long userId);

    boolean existsByUser_Id(Long userId);

    boolean existsBySlug(String slug);
}
