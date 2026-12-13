package com.auth.Identra.service.impl;

import com.auth.Identra.dto.response.RefreshRotationResult;
import com.auth.Identra.dto.response.TokenResponse;
import com.auth.Identra.entity.RefreshToken;
import com.auth.Identra.entity.UserSessions;
import com.auth.Identra.entity.Users;
import com.auth.Identra.repository.RefreshTokenRepository;
import com.auth.Identra.repository.UserSessionsRepository;
import com.auth.Identra.security.JwtService;
import com.auth.Identra.service.RefreshTokenService;
import com.auth.Identra.util.TokenHashUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserSessionsRepository userSessionsRepository;

    @Override
    @Transactional
    public RefreshRotationResult rotate(String oldToken) {

        // Validate JWT signature and expiration
        Claims claims;

        try {
            claims = jwtService.parseToken(oldToken).getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            return RefreshRotationResult.rejected();
        }

        // Only refresh tokens are accepted here
        if (!"REFRESH".equals(claims.get("tokenType", String.class))) {
            return RefreshRotationResult.rejected();
        }

        UUID familyId;
        UUID sessionId;

        try {
            familyId = UUID.fromString(
                    claims.get("familyId", String.class)
            );

            sessionId = UUID.fromString(
                    claims.get("sessionId", String.class)
            );
        } catch (RuntimeException ex) {
            return RefreshRotationResult.rejected();
        }

        // Find and lock the stored refresh token
        String tokenHash = TokenHashUtil.hash(oldToken);

        RefreshToken oldRecord = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElse(null);

        if (oldRecord == null) {
            return RefreshRotationResult.rejected();
        }

        // Check token claims against database record
        if (!oldRecord.getFamilyId().equals(familyId)
                || !oldRecord.getSession().getId().equals(sessionId)
                || !oldRecord.getSession().getUser().getId().toString()
                .equals(claims.getSubject())) {

            return RefreshRotationResult.rejected();
        }

        // Detect reuse of an already-rotated token
        if (oldRecord.getRevokedAt() != null) {

            List<RefreshToken> familyTokens =
                    refreshTokenRepository.findAllByFamilyId(familyId);

            Instant now = Instant.now();

            for (RefreshToken token : familyTokens) {
                if (token.getRevokedAt() == null) {
                    token.setRevokedAt(now);
                }
            }

            UserSessions session = oldRecord.getSession();
            session.setRevokedAt(now);
            session.setRevokeReason("Refresh token reuse detected");

            userSessionsRepository.save(session);

            return RefreshRotationResult.rejected();
        }

        // Validate session and user
        UserSessions session = oldRecord.getSession();
        Users user = session.getUser();

        Instant now = Instant.now();

        if (session.getRevokedAt() != null
                || session.getExpiresAt() == null
                || !session.getExpiresAt().isAfter(now)
                || !user.isEnabled()
                || !user.isAccountNonLocked()) {

            return RefreshRotationResult.rejected();
        }

        // Generate replacement refresh token
        String newRefreshToken = jwtService.generateRefreshToken(
                user,
                session.getId(),
                familyId
        );

        RefreshToken newRecord = new RefreshToken();

        newRecord.setSession(session);
        newRecord.setFamilyId(familyId);
        newRecord.setTokenHash(TokenHashUtil.hash(newRefreshToken));
        newRecord.setExpiresAt(jwtService.getExpiration(newRefreshToken).toInstant());
        newRecord.setCreatedAt(now);

        RefreshToken savedNewRecord =
                refreshTokenRepository.save(newRecord);

        // Revoke old token and link replacement
        oldRecord.setRevokedAt(now);
        oldRecord.setReplacedByToken(savedNewRecord);

        // Update session activity
        session.setLastActiveAt(now);

        session.setExpiresAt(
                now.plusSeconds(30L * 24 * 60 * 60)
        );

        userSessionsRepository.save(session);

        // Generate new access token
        String newAccessToken = jwtService.generateAccessToken(user, session.getId());

//        TokenResponse response = new TokenResponse(
//                newAccessToken
//        );

        return RefreshRotationResult.success(
                new TokenResponse(newAccessToken),
                newRefreshToken
        );
    }
}