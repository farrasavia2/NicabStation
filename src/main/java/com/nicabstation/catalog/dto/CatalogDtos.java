package com.nicabstation.catalog.dto;

import com.nicabstation.catalog.enums.ProductType;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;

import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {}

    public record CreateCategoryRequest(

            @NotBlank
            @Size(max = 100)
            String name,

            @NotBlank
            @Size(max = 100)
            @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$")
            String slug,

            @Positive
            Long parentId

    ) {}

    public record CategoryResponse(
            Long id,
            String name,
            String slug,
            Long parentId,
            boolean active
    ) {}

    public record CreateProductRequest(

            @NotNull
            @Positive
            Long categoryId,

            @NotBlank
            @Size(max = 80)
            @Pattern(regexp = "^[A-Za-z0-9_-]+$")
            String sku,

            @NotBlank
            @Size(max = 200)
            String name,

            @NotBlank
            @Size(max = 2000)
            String description,

            @NotNull
            ProductType productType,

            @NotBlank
            @Size(max = 50)
            String platform,

            @NotBlank
            @Size(max = 30)
            String region

    ) {}

    public record ProductResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String sku,
            String name,
            String description,
            String productType,
            String platform,
            String region,
            String status
    ) {}
}