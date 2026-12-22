package com.nicabstation.catalog.controller;

import com.nicabstation.catalog.dto.CatalogDtos;
import com.nicabstation.catalog.enums.ProductType;
import com.nicabstation.catalog.service.CatalogService;
import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.common.response.PageResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    @Autowired
    CatalogService catalogService;


    @GetMapping("/categories")
    public ApiResponse<List<CatalogDtos.CategoryResponse>> categories() {

        return ApiResponse.success(
                catalogService.getCategories(),
                "Categories retrieved successfully"
        );
    }

    @GetMapping("/products")
    public ApiResponse<PageResponse<CatalogDtos.ProductResponse>> products(

            @RequestParam(defaultValue = "") String keyword,

            @RequestParam(defaultValue = "0") Long categoryId,

            @RequestParam(required = false) ProductType type,

            @RequestParam(defaultValue = "") String platform,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                catalogService.searchProducts(
                        keyword,
                        categoryId,
                        type,
                        platform,
                        page,
                        size
                ),
                "Products retrieved successfully"
        );
    }
}
