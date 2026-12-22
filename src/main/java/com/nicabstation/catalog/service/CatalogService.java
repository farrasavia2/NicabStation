package com.nicabstation.catalog.service;

import com.nicabstation.catalog.dto.CatalogDtos;
import com.nicabstation.catalog.entity.CategoryEntity;
import com.nicabstation.catalog.entity.ProductEntity;
import com.nicabstation.catalog.enums.ProductStatus;
import com.nicabstation.catalog.enums.ProductType;
import com.nicabstation.catalog.repository.CategoryRepository;
import com.nicabstation.catalog.repository.ProductRepository;
import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.common.response.PageResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CatalogService {

    @Autowired
    CategoryRepository categoryRepository;

    @Autowired
    ProductRepository productRepository;

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public CatalogDtos.CategoryResponse createCategory(
            CatalogDtos.CreateCategoryRequest request) {

        if (categoryRepository.existsBySlug(request.slug())) {

            throw new BusinessException(
                    "CATEGORY_ALREADY_EXISTS",
                    "Category slug already exists",
                    HttpStatus.CONFLICT
            );
        }

        CategoryEntity category = new CategoryEntity();

        category.setName(request.name().trim());
        category.setSlug(request.slug());
        category.setActive(true);

        if (request.parentId() != null) {

            CategoryEntity parent = findActiveCategory(
                    request.parentId()
            );

            category.setParent(parent);
        }

        return toCategoryResponse(
                categoryRepository.saveAndFlush(category)
        );
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.CategoryResponse> getCategories() {

        return categoryRepository
                .findAllByActiveTrueOrderByNameAsc()
                .stream()
                .map(this::toCategoryResponse)
                .toList();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public CatalogDtos.ProductResponse createProduct(
            CatalogDtos.CreateProductRequest request) {

        String sku = request.sku().toUpperCase(Locale.ROOT);

        if (productRepository.existsBySku(sku)) {

            throw new BusinessException(
                    "SKU_ALREADY_EXISTS",
                    "Product SKU already exists",
                    HttpStatus.CONFLICT
            );
        }

        CategoryEntity category = findActiveCategory(
                request.categoryId()
        );

        ProductEntity product = new ProductEntity();

        product.setCategory(category);
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setDescription(request.description().trim());
        product.setProductType(request.productType());

        product.setPlatform(
                request.platform().trim().toUpperCase(Locale.ROOT)
        );

        product.setRegion(
                request.region().trim().toUpperCase(Locale.ROOT)
        );

        product.setStatus(ProductStatus.ACTIVE);

        ProductEntity savedProduct =
                productRepository.saveAndFlush(product);

        return new CatalogDtos.ProductResponse(
                savedProduct.getId(),
                category.getId(),
                category.getName(),
                savedProduct.getSku(),
                savedProduct.getName(),
                savedProduct.getDescription(),
                savedProduct.getProductType().name(),
                savedProduct.getPlatform(),
                savedProduct.getRegion(),
                savedProduct.getStatus().name()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<CatalogDtos.ProductResponse> searchProducts(
            String keyword,
            Long categoryId,
            ProductType type,
            String platform,
            int page,
            int size) {

        if (page < 0 || size < 1 || size > 100 || categoryId < 0) {

            throw new BusinessException(
                    "INVALID_SEARCH_PARAMETER",
                    "Invalid pagination or category parameter",
                    HttpStatus.BAD_REQUEST
            );
        }

        var products = productRepository.searchProducts(
                keyword.trim(),
                categoryId,
                type == null ? "" : type.name(),
                platform.trim().toUpperCase(Locale.ROOT),
                PageRequest.of(page, size)
        );

        return PageResponse.from(
                products.map(product -> new CatalogDtos.ProductResponse(
                        product.getId(),
                        product.getCategoryId(),
                        product.getCategoryName(),
                        product.getSku(),
                        product.getName(),
                        product.getDescription(),
                        product.getProductType(),
                        product.getPlatform(),
                        product.getRegion(),
                        product.getStatus()
                ))
        );
    }

    private CategoryEntity findActiveCategory(Long id) {

        return categoryRepository.findById(id)
                .filter(CategoryEntity::isActive)
                .orElseThrow(() ->
                        new BusinessException(
                                "CATEGORY_NOT_FOUND",
                                "Active category not found",
                                HttpStatus.NOT_FOUND
                        )
                );
    }

    private CatalogDtos.CategoryResponse toCategoryResponse(
            CategoryEntity category) {

        return new CatalogDtos.CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getParent() == null
                        ? null
                        : category.getParent().getId(),
                category.isActive()
        );
    }
}
