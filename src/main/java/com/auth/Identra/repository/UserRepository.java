package com.auth.Identra.repository;

import com.auth.Identra.entity.Users;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<Users, UUID> {

    @EntityGraph(attributePaths = {"userCredentials", "roles"})
    Optional<Users> findByEmail(String email);

    Optional<Users> findByUsername(String username);

    @EntityGraph(attributePaths = {"userCredentials", "roles"})
    Optional<Users> findByEmailIgnoreCaseOrUsernameIgnoreCase(
            String email,
            String username
    );

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    @EntityGraph(attributePaths = {
            "roles",
            "roles.permissions",
            "userCredentials"
    })
    @Query("SELECT DISTINCT u FROM Users u WHERE u.id = :userId")
    Optional<Users> findByIdWithAuthDetails(
            @Param("userId") UUID userId
    );

    @Query("""
        SELECT DISTINCT u
        FROM Users u
        LEFT JOIN FETCH u.userProfile
        WHERE u.id = :userId
        """)
    Optional<Users> findByIdWithProfile(
            @Param("userId") UUID userId
    );
}
