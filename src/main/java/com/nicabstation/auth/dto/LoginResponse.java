package com.nicabstation.auth.dto;


public record LoginResponse(

        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshToken
) {}
