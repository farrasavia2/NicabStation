package com.nicabstation.common.exception;


import org.springframework.http.HttpStatus;

public class RefreshTokenException extends BusinessException {

    public RefreshTokenException() {
        super(
                "INVALID_REFRESH_TOKEN",
                "Refresh token is invalid, expired or revoked",
                HttpStatus.UNAUTHORIZED
        );
    }
}
