package com.auth.Identra.repository;

import com.auth.Identra.entity.UserCredentials;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface UserCredentialsRepository extends JpaRepository<UserCredentials, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT c FROM UserCredentials c
    WHERE c.user.id = :userId
    """)
    Optional<UserCredentials> findByUserIdForUpdate(
            @Param("userId") UUID userId
    );

    Optional<UserCredentials> findByUserId(UUID userId);
}
