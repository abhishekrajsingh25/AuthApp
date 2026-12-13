package com.auth.Identra.service.impl;

import com.auth.Identra.entity.PasswordHistory;
import com.auth.Identra.entity.UserCredentials;
import com.auth.Identra.exception.ResourceAlreadyExistsException;
import com.auth.Identra.repository.PasswordHistoryRepository;
import com.auth.Identra.repository.UserCredentialsRepository;
import com.auth.Identra.service.PasswordService;
import com.auth.Identra.service.SessionService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PasswordServiceImpl implements PasswordService {

    private final UserCredentialsRepository credentialsRepository;
    private final PasswordHistoryRepository passwordHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;

    @Override
    @Transactional
    public void changePassword(
            UUID userId,
            String currentPassword,
            String newPassword
    ) {

        UserCredentials credentials = credentialsRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid credentials")
                );

        // 1. Verify current password
        if (!passwordEncoder.matches(
                currentPassword,
                credentials.getPasswordHash()
        )) {
            throw new BadCredentialsException(
                    "Current password is incorrect"
            );
        }

        // 2. Prevent using the current password again
        if (passwordEncoder.matches(
                newPassword,
                credentials.getPasswordHash()
        )) {
            throw new ResourceAlreadyExistsException(
                    "New password must be different from current password"
            );
        }

        // 3. Check the last five historical passwords
        List<PasswordHistory> history =
                passwordHistoryRepository
                        .findTop3ByUser_IdOrderByCreatedAtDesc(userId);

        for (PasswordHistory oldPassword : history) {
            if (passwordEncoder.matches(
                    newPassword,
                    oldPassword.getPasswordHash()
            )) {
                throw new ResourceAlreadyExistsException(
                        "You cannot reuse one of your recent passwords"
                );
            }
        }

        Instant now = Instant.now();

        // 4. Store current password in history
        PasswordHistory passwordHistory = new PasswordHistory();

        passwordHistory.setUser(credentials.getUser());
        passwordHistory.setPasswordHash(
                credentials.getPasswordHash()
        );

        passwordHistoryRepository.save(passwordHistory);

        // 5. Encode and update new password
        credentials.setPasswordHash(
                passwordEncoder.encode(newPassword)
        );

        credentials.setPasswordChangedAt(now);
        credentials.setFailedLoginAttempts(0);
        credentials.setLockedUntil(null);

        credentialsRepository.save(credentials);

        // 6. Revoke all existing sessions
        sessionService.logoutAll(userId);
    }
}

