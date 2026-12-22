package com.nicabstation.auth.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class RefreshTokenRepository {

    @Autowired
    JdbcTemplate jdbcTemplate;

    public record RefreshSession(
            UUID id,
            Long userId,
            Instant expiresAt,
            boolean revoked
    ) {}

    public void createSession(
            UUID sessionId,
            Long userId,
            Instant createdAt,
            Instant expiresAt) {

        jdbcTemplate.update("""
            INSERT INTO refresh_sessions
                (id, user_id, created_at, expires_at)
            VALUES (?, ?, ?, ?)
            """,
                sessionId,
                userId,
                Timestamp.from(createdAt),
                Timestamp.from(expiresAt)
        );
    }

    public void insertToken(
            String tokenHash,
            UUID sessionId,
            Instant createdAt) {

        jdbcTemplate.update("""
            INSERT INTO refresh_tokens
                (token_hash, session_id, created_at)
            VALUES (?, ?, ?)
            """,
                tokenHash,
                sessionId,
                Timestamp.from(createdAt)
        );
    }

    public Optional<UUID> findSessionId(String tokenHash) {

        return jdbcTemplate.query("""
            SELECT session_id
            FROM refresh_tokens
            WHERE token_hash = ?
            """,
                (rs, rowNum) ->
                        rs.getObject("session_id", UUID.class),
                tokenHash
        ).stream().findFirst();
    }

    public Optional<RefreshSession> lockSession(UUID sessionId) {

        return jdbcTemplate.query("""
            SELECT
                id,
                user_id,
                expires_at,
                revoked_at IS NOT NULL AS revoked
            FROM refresh_sessions
            WHERE id = ?
            FOR UPDATE
            """,
                (rs, rowNum) -> new RefreshSession(
                        rs.getObject("id", UUID.class),
                        rs.getLong("user_id"),
                        rs.getTimestamp("expires_at").toInstant(),
                        rs.getBoolean("revoked")
                ),
                sessionId
        ).stream().findFirst();
    }

    public boolean isTokenUsed(String tokenHash) {

        return Boolean.TRUE.equals(
                jdbcTemplate.queryForObject("""
                SELECT used_at IS NOT NULL
                FROM refresh_tokens
                WHERE token_hash = ?
                """,
                        Boolean.class,
                        tokenHash
                )
        );
    }

    public void markTokenUsed(String tokenHash, Instant usedAt) {

        int updated = jdbcTemplate.update("""
            UPDATE refresh_tokens
            SET used_at = ?
            WHERE token_hash = ?
              AND used_at IS NULL
            """,
                Timestamp.from(usedAt),
                tokenHash
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Refresh token could not be rotated"
            );
        }
    }

    public void revokeSession(UUID sessionId, Instant revokedAt) {

        jdbcTemplate.update("""
            UPDATE refresh_sessions
            SET revoked_at = ?
            WHERE id = ?
              AND revoked_at IS NULL
            """,
                Timestamp.from(revokedAt),
                sessionId
        );
    }
}
