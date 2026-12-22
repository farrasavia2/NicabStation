package com.nicabstation.inventory.controller;

import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.inventory.dto.InventoryDtos;
import com.nicabstation.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/seller/listings/{listingId}/inventory")
public class InventoryController {


    @Autowired
    InventoryService inventoryService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InventoryDtos.StockSummaryResponse> upload(
            @PathVariable Long listingId,
            @Valid @RequestBody InventoryDtos.UploadInventoryRequest request,
            Authentication authentication
    ) {

        return ApiResponse.success(
                inventoryService.upload(
                        listingId,
                        authentication.getName(),
                        request
                ),
                "Inventory uploaded successfully"
        );
    }

    @GetMapping
    public ApiResponse<InventoryDtos.StockSummaryResponse> getStock(
            @PathVariable Long listingId,
            Authentication authentication
    ) {

        return ApiResponse.success(
                inventoryService.getStock(
                        listingId,
                        authentication.getName()
                ),
                "Stock retrieved successfully"
        );
    }
}
