package com.auth.Identra.service;

import com.auth.Identra.dto.response.SessionResponse;
import com.auth.Identra.entity.UserSessions;
import com.auth.Identra.entity.Users;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.UUID;

public interface SessionService {

    UserSessions createSession(Users user, HttpServletRequest request, int maxDevices);

    boolean isSessionActive(UUID sessionId, UUID userId);

    List<SessionResponse> getActiveSessions(
            UUID userId,
            UUID currentSessionId
    );

    void revokeSession(UUID sessionId, UUID userId);

    void logout(UUID sessionId, UUID userId);

    void logoutAll(UUID userId);
}
