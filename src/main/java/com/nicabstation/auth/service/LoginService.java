package com.nicabstation.auth.service;

import com.nicabstation.auth.dto.LoginRequest;
import com.nicabstation.auth.dto.LoginResponse;
import com.nicabstation.common.exception.BusinessException;
import com.nicabstation.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

@Service
public class LoginService {

    @Autowired
    AuthenticationManager authenticationManager;

    @Autowired
    JwtTokenService jwtTokenService;

    @Autowired
    RefreshTokenService refreshTokenService;


    public LoginResponse login(LoginRequest request) {

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw invalidCredentials();
        }

        try {
            Authentication authentication =
                    authenticationManager.authenticate(
                            UsernamePasswordAuthenticationToken.unauthenticated(
                                    request.username().toLowerCase(Locale.ROOT),
                                    request.password()
                            )
                    );

            Jwt jwt = jwtTokenService.generateToken(authentication);

            String refreshToken = refreshTokenService.createSession(
                    authentication.getName()
            );

            assert jwt.getIssuedAt() != null;
            return new LoginResponse(
                    jwt.getTokenValue(),
                    "Bearer",
                    Duration.between(
                            jwt.getIssuedAt(),
                            jwt.getExpiresAt()
                    ).toSeconds(),
                    refreshToken
            );

        } catch (BadCredentialsException | AccountStatusException ex) {
            throw invalidCredentials();
        }
    }

    private BusinessException invalidCredentials() {

        return new BusinessException(
                "INVALID_CREDENTIALS",
                "Invalid username or password",
                HttpStatus.UNAUTHORIZED
        );
    }
}
