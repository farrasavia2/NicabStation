package com.nicabstation.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RefreshTokenRequest(

        @NotBlank(message = "Refresh token is required")
        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid refresh token format"
        )
        String refreshToken
) {}
