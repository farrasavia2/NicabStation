package com.nicabstation.user.Controller;

import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.user.dto.UserRoleResponse;
import com.nicabstation.user.service.AdminUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    @Autowired
    AdminUserService adminUserService;

    @PutMapping("/{userId}/roles/seller")
    public ApiResponse<UserRoleResponse> grantSellerRole(
            @PathVariable Long userId) {

        return ApiResponse.success(
                adminUserService.grantSellerRole(userId),
                "Seller role granted successfully"
        );
    }
}
