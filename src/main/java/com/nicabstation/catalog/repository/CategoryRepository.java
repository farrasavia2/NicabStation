package com.nicabstation.catalog.repository;

import com.nicabstation.catalog.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository
        extends JpaRepository<CategoryEntity, Long> {

    boolean existsBySlug(String slug);

    List<CategoryEntity> findAllByActiveTrueOrderByNameAsc();
}
