package com.auth.Identra.repository;

import com.auth.Identra.entity.UserSessions;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface UserSessionsRepository
        extends JpaRepository<UserSessions, UUID> {

    @Query("""
        SELECT COUNT(s) > 0
        FROM UserSessions s
        WHERE s.id = :sessionId
          AND s.user.id = :userId
          AND s.revokedAt IS NULL
          AND s.expiresAt > :now
    """)
    boolean isSessionActive(
            UUID sessionId,
            UUID userId,
            Instant now
    );

    long countByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
            UUID userId,
            Instant now
    );

    List<UserSessions> findAllByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
            UUID userId,
            Instant now
    );

    @Modifying
    @Query("""
    UPDATE UserSessions s
    SET s.revokedAt = :now,
        s.revokeReason = :reason
    WHERE s.id = :sessionId
      AND s.user.id = :userId
      AND s.revokedAt IS NULL
    """)
    int revokeSession(
            @Param("sessionId") UUID sessionId,
            @Param("userId") UUID userId,
            @Param("now") Instant now,
            @Param("reason") String reason
    );

    @Modifying
    @Query("""
    UPDATE UserSessions s
    SET s.revokedAt = :now,
        s.revokeReason = :reason
    WHERE s.user.id = :userId
      AND s.revokedAt IS NULL
    """)
    int revokeAllSessions(
            @Param("userId") UUID userId,
            @Param("now") Instant now,
            @Param("reason") String reason
    );

}
