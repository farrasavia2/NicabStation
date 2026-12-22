package com.nicabstation.auth.controller;

import com.nicabstation.auth.dto.LoginRequest;
import com.nicabstation.auth.dto.LoginResponse;
import com.nicabstation.auth.dto.RefreshTokenRequest;
import com.nicabstation.auth.service.AuthService;
import com.nicabstation.auth.service.LoginService;
import com.nicabstation.auth.service.RefreshTokenService;
import com.nicabstation.common.response.ApiResponse;
import com.nicabstation.user.dto.RegisterRequest;
import com.nicabstation.user.dto.RegisterResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api/v1/auth")
public class AuthController {

    @Autowired
    AuthService authService;

    @Autowired
    LoginService loginService;

    @Autowired
    RefreshTokenService refreshTokenService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        authService.register(request),
                        "User registered successfully"
                ));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        loginService.login(request),
                        "Login successful"
                )
        );
    }

    @GetMapping("/test")
    public ApiResponse<Map<String, Object>> me(
            @AuthenticationPrincipal Jwt jwt) {

        List<String> roles = jwt.getClaimAsStringList("roles");
        assert roles != null;
        String subject = jwt.getSubject();
        assert subject != null;
        Map<String, Object> data = Map.of(
                "username", subject,
                "roles", roles
        );

        return ApiResponse.success(
                data,
                "Authenticated user retrieved successfully"
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        refreshTokenService.refresh(request.refreshToken()),
                        "Token refreshed successfully"
                )
        );
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @Valid @RequestBody RefreshTokenRequest request) {

        refreshTokenService.logout(request.refreshToken());

        return ApiResponse.success(
                null,
                "Logout successful"
        );
    }
}
