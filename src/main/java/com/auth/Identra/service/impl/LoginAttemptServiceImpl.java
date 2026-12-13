package com.auth.Identra.service.impl;

import com.auth.Identra.entity.UserCredentials;
import com.auth.Identra.exception.ResourceNotFoundException;
import com.auth.Identra.repository.UserCredentialsRepository;
import com.auth.Identra.service.LoginAttemptService;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoginAttemptServiceImpl implements LoginAttemptService {

    private final UserCredentialsRepository credentialsRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedAttempt(UserCredentials credentials) {

        int attempts = credentials.getFailedLoginAttempts() + 1;

        credentials.setFailedLoginAttempts(attempts);

        if (attempts >= 5) {
            credentials.setLockedUntil(
                    Instant.now().plusSeconds(15 * 60)
            );
        }

        credentialsRepository.save(credentials);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void resetExpiredLock(UUID userId) {

        UserCredentials credentials = credentialsRepository
                .findByUserIdForUpdate(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Credentials not found")
                );

        Instant now = Instant.now();

        if (credentials.getLockedUntil() != null
                && !credentials.getLockedUntil().isAfter(now)) {

            credentials.setFailedLoginAttempts(0);
            credentials.setLockedUntil(null);
        }
    }
}
