package com.nicabstation.auth.service;

import com.nicabstation.auth.dto.LoginResponse;
import com.nicabstation.auth.repository.RefreshTokenRepository;
import com.nicabstation.common.exception.RefreshTokenException;
import com.nicabstation.security.JwtTokenService;
import com.nicabstation.user.entity.UserEntity;
import com.nicabstation.user.enums.UserStatus;
import com.nicabstation.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    @Value("${nicab.jwt.refresh-token-days}")
    long refreshTokenDays;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;
    @Autowired
    UserRepository userRepository;
    @Autowired
    JwtTokenService jwtTokenService;


    @Transactional
    public String createSession(String username) {

        UserEntity user = userRepository.findByUsername(username)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(RefreshTokenException::new);

        Instant now = Instant.now();
        UUID sessionId = UUID.randomUUID();

        refreshTokenRepository.createSession(
                sessionId,
                user.getId(),
                now,
                now.plus(refreshTokenDays, ChronoUnit.DAYS)
        );

        return issueRefreshToken(sessionId, now);
    }

    @Transactional(
            isolation = Isolation.READ_COMMITTED,
            noRollbackFor = RefreshTokenException.class
    )
    public LoginResponse refresh(String rawToken) {

        String tokenHash = hashToken(rawToken);

        UUID sessionId = refreshTokenRepository
                .findSessionId(tokenHash)
                .orElseThrow(RefreshTokenException::new);

        var session = refreshTokenRepository
                .lockSession(sessionId)
                .orElseThrow(RefreshTokenException::new);

        Instant now = Instant.now();

        if (session.revoked()
                || !session.expiresAt().isAfter(now)) {

            throw new RefreshTokenException();
        }


        if (refreshTokenRepository.isTokenUsed(tokenHash)) {

            refreshTokenRepository.revokeSession(sessionId, now);

            throw new RefreshTokenException();
        }

        UserEntity user = userRepository
                .findById(session.userId())
                .orElseThrow(RefreshTokenException::new);

        if (user.getStatus() != UserStatus.ACTIVE) {

            refreshTokenRepository.revokeSession(sessionId, now);

            throw new RefreshTokenException();
        }

        var authorities = user.getRoles()
                .stream()
                .map(role -> new SimpleGrantedAuthority(
                        "ROLE_" + role.getName().name()
                ))
                .toList();

        var authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        user.getUsername(),
                        null,
                        authorities
                );

        Jwt jwt = jwtTokenService.generateToken(authentication);

        refreshTokenRepository.markTokenUsed(tokenHash, now);

        String newRefreshToken = issueRefreshToken(
                sessionId,
                now
        );

        return new LoginResponse(
                jwt.getTokenValue(),
                "Bearer",
                Duration.between(
                        jwt.getIssuedAt(),
                        jwt.getExpiresAt()
                ).toSeconds(),
                newRefreshToken
        );
    }

    @Transactional
    public void logout(String rawToken) {

        String tokenHash = hashToken(rawToken);

        refreshTokenRepository.findSessionId(tokenHash)
                .ifPresent(sessionId ->
                        refreshTokenRepository.lockSession(sessionId)
                                .ifPresent(session ->
                                        refreshTokenRepository.revokeSession(
                                                sessionId,
                                                Instant.now()
                                        )
                                )
                );
    }

    private String issueRefreshToken(UUID sessionId, Instant now) {

        byte[] bytes = new byte[32];

        RANDOM.nextBytes(bytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        refreshTokenRepository.insertToken(
                hashToken(rawToken),
                sessionId,
                now
        );

        return rawToken;
    }

    private String hashToken(String rawToken) {

        try {
            byte[] hash = MessageDigest
                    .getInstance("SHA-256")
                    .digest(
                            rawToken.getBytes(StandardCharsets.UTF_8)
                    );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {

            throw new IllegalStateException(
                    "SHA-256 is unavailable",
                    ex
            );
        }

    }
}
