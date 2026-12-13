package com.auth.Identra.service;

import com.auth.Identra.entity.UserCredentials;

import java.util.UUID;

public interface LoginAttemptService {

    void recordFailedAttempt(UserCredentials credentials);

    void resetExpiredLock(UUID userId);
}
