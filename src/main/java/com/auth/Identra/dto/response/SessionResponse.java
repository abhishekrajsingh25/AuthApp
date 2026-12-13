package com.auth.Identra.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class SessionResponse {

    private UUID id;

    private String ipAddress;
    private String userAgent;

    private String deviceType;
    private String deviceName;
    private String browser;
    private String operatingSystem;

    private Instant createdAt;
    private Instant lastActiveAt;
    private Instant expiresAt;

    private boolean current;
}