package com.auth.Identra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(
        name = "user_sessions",
        indexes = {
                @Index(
                        name = "idx_user_sessions_user_id",
                        columnList = "user_id"
                )
        }
)
public class UserSessions {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private Users user;

    private String ipAddress;

    @Column(length = 1000)
    private String userAgent;

    private String deviceType;

    private String deviceName;

    private String browser;

    private String operatingSystem;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant lastActiveAt;

    private Instant expiresAt;

    private Instant revokedAt;

    private String revokeReason;
}
