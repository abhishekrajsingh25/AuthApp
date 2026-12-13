package com.auth.Identra.service.impl;

import com.auth.Identra.dto.DeviceInfo;
import com.auth.Identra.dto.response.SessionResponse;
import com.auth.Identra.entity.UserSessions;
import com.auth.Identra.entity.Users;
import com.auth.Identra.exception.DeviceLimitExceededException;
import com.auth.Identra.repository.RefreshTokenRepository;
import com.auth.Identra.repository.UserSessionsRepository;
import com.auth.Identra.service.DeviceInfoService;
import com.auth.Identra.service.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class SessionServiceImpl implements SessionService {

    private final DeviceInfoService deviceInfoService;
    private final UserSessionsRepository sessionsRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    @Override
    @Transactional
    public UserSessions createSession(Users user, HttpServletRequest request, int maxDevices) {
        Instant now = Instant.now();

        // 1. Count active sessions
        long activeSessions =
                sessionsRepository
                        .countByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
                                user.getId(),
                                now
                        );

        // 2. Check subscription device limit
        if (activeSessions >= maxDevices) {
            throw new DeviceLimitExceededException(
                    "Your subscription device limit has been reached."
            );
        }

        // 3. Extract device information
        DeviceInfo device =
                deviceInfoService.extractDeviceInfo(request);

        // 4. Create session
        UserSessions session = new UserSessions();

        session.setUser(user);
        session.setIpAddress(device.ipAddress());
        session.setUserAgent(device.userAgent());
        session.setDeviceType(device.deviceType());
        session.setDeviceName(device.deviceName());
        session.setBrowser(device.browser());
        session.setOperatingSystem(device.operatingSystem());

        session.setCreatedAt(now);
        session.setLastActiveAt(now);

        // 30-day session lifetime
        session.setExpiresAt(now.plusSeconds(30L * 24 * 60 * 60));

        // 5. Save session
        return sessionsRepository.save(session);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSessionActive(UUID sessionId, UUID userId) {

        if (sessionId == null || userId == null) {
            return false;
        }

        return sessionsRepository.isSessionActive(
                sessionId,
                userId,
                Instant.now()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessionResponse> getActiveSessions(
            UUID userId,
            UUID currentSessionId
    ) {
        Instant now = Instant.now();

        return sessionsRepository
                .findAllByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(userId, now)
                .stream()
                .map(session -> SessionResponse.builder()
                        .id(session.getId())
                        .ipAddress(session.getIpAddress())
                        .userAgent(session.getUserAgent())
                        .deviceType(session.getDeviceType())
                        .deviceName(session.getDeviceName())
                        .browser(session.getBrowser())
                        .operatingSystem(session.getOperatingSystem())
                        .createdAt(session.getCreatedAt())
                        .lastActiveAt(session.getLastActiveAt())
                        .expiresAt(session.getExpiresAt())
                        .current(session.getId().equals(currentSessionId))
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public void revokeSession(UUID sessionId, UUID userId) {
        logout(sessionId, userId);
    }

    @Override
    @Transactional
    public void logout(UUID sessionId, UUID userId) {

        Instant now = Instant.now();

        // Revoke only this user's current session
        int revoked = sessionsRepository.revokeSession(
                sessionId,
                userId,
                now,
                "User logged out"
        );

        // Revoke refresh tokens only if the session belonged
        // to this user and was successfully revoked
        if (revoked > 0) {
            refreshTokenRepository.revokeAllBySessionId(
                    sessionId,
                    now
            );
        }
    }

    @Override
    @Transactional
    public void logoutAll(UUID userId) {

        Instant now = Instant.now();

        // Revoke all active sessions
        sessionsRepository.revokeAllSessions(
                userId,
                now,
                "User logged out from all devices"
        );

        // Revoke all active refresh tokens belonging to the user
        refreshTokenRepository.revokeAllByUserId(
                userId,
                now
        );
    }
}
