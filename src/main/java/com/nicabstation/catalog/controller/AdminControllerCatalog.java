package com.nicabstation.catalog.controller;

import com.nicabstation.catalog.dto.CatalogDtos;
import com.nicabstation.catalog.service.CatalogService;
import com.nicabstation.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminControllerCatalog {

    @Autowired
    CatalogService catalogService;

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<CatalogDtos.CategoryResponse>> createCategory(
            @Valid @RequestBody CatalogDtos.CreateCategoryRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        catalogService.createCategory(request),
                        "Category created successfully"
                ));
    }

    @PostMapping("/products")
    public ResponseEntity<ApiResponse<CatalogDtos.ProductResponse>> createProduct(
            @Valid @RequestBody CatalogDtos.CreateProductRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        catalogService.createProduct(request),
                        "Product created successfully"
                ));
    }
}

