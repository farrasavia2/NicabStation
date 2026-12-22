package com.nicabstation.user.Controller;

import com.nicabstation.common.response.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class RoleAccessController {

    @GetMapping("/buyer/test")
    @PreAuthorize("hasRole('BUYER')")
    public ApiResponse<String> buyerTest() {

        return ApiResponse.success(
                "BUYER",
                "Buyer access granted"
        );
    }

    @GetMapping("/seller/test")
    @PreAuthorize("hasRole('SELLER')")
    public ApiResponse<String> sellerTest() {

        return ApiResponse.success(
                "SELLER",
                "Seller access granted"
        );
    }

    @GetMapping("/admin/test")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> adminTest() {

        return ApiResponse.success(
                "ADMIN",
                "Admin access granted"
        );
    }
}
