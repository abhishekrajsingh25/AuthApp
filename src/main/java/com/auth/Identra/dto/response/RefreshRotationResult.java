package com.auth.Identra.dto.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class RefreshRotationResult {

    private final boolean success;
    private final TokenResponse tokenResponse;
    private final String refreshToken;

    public static RefreshRotationResult success(
            TokenResponse response,
            String refreshToken
    ) {
        return new RefreshRotationResult(true, response, refreshToken);
    }

    public static RefreshRotationResult rejected() {
        return new RefreshRotationResult(false, null, null);
    }
}
