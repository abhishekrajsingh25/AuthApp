package com.auth.Identra.repository;

import com.auth.Identra.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r FROM RefreshToken r
        JOIN FETCH r.session s
        JOIN FETCH s.user u
        WHERE r.tokenHash = :tokenHash
    """)
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    List<RefreshToken> findAllByFamilyId(UUID familyId);

    @Modifying
    @Query("""
    UPDATE RefreshToken r
    SET r.revokedAt = :now
    WHERE r.session.id = :sessionId
      AND r.revokedAt IS NULL
    """)
    int revokeAllBySessionId(
            @Param("sessionId") UUID sessionId,
            @Param("now") Instant now
    );

    @Modifying
    @Query("""
    UPDATE RefreshToken r
    SET r.revokedAt = :now
    WHERE r.session.user.id = :userId
      AND r.revokedAt IS NULL
    """)
    int revokeAllByUserId(
            @Param("userId") UUID userId,
            @Param("now") Instant now
    );
}