package com.auth.Identra.controller;

import com.auth.Identra.dto.request.*;
import com.auth.Identra.dto.response.*;
import com.auth.Identra.entity.Users;
import com.auth.Identra.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final SessionService sessionService;
    private final RefreshTokenCookieService cookieService;
    private final PasswordService passwordService;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        LoginResponse response =
                authService.login(request, httpRequest);

        cookieService.addRefreshTokenCookie(
                httpResponse,
                response.getRefreshToken()
        );

        return ResponseEntity.ok(
                new TokenResponse(
                        response.getAccessToken()
                )
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(name = "IDENTRA_REFRESH", required = false)
            String refreshToken,
            HttpServletResponse response
    ) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Refresh token missing");
        }

        RefreshRotationResult result =
                refreshTokenService.rotate(refreshToken);

        if (!result.isSuccess()) {
            cookieService.clearRefreshTokenCookie(response);

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid or expired refresh token");
        }

        cookieService.addRefreshTokenCookie(
                response,
                result.getRefreshToken()
        );

        return ResponseEntity.ok(result.getTokenResponse());
    }

    @GetMapping("/sessions")
    public ResponseEntity<?> getActiveSessions(
            @AuthenticationPrincipal Users user,
            @RequestAttribute("sessionId") UUID currentSessionId
    ) {
        return ResponseEntity.ok(
                sessionService.getActiveSessions(
                        user.getId(),
                        currentSessionId
                )
        );
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<?> revokeSession(
            @PathVariable UUID sessionId,
            @AuthenticationPrincipal Users user
    ) {
        sessionService.revokeSession(sessionId, user.getId());

        return ResponseEntity.ok(
                new LogoutResponse("Session revoked successfully")
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<LogoutResponse> logout(
            @AuthenticationPrincipal Users user,
            @RequestAttribute("sessionId") UUID sessionId,
            HttpServletResponse response
    ) {

        sessionService.logout(sessionId, user.getId());

        cookieService.clearRefreshTokenCookie(response);

        return ResponseEntity.ok(
                new LogoutResponse("Logged out successfully")
        );
    }

    @PostMapping("/logout-all")
    public ResponseEntity<LogoutResponse> logoutAll(
            @AuthenticationPrincipal Users user,
            HttpServletResponse response
    ) {

        sessionService.logoutAll(user.getId());

        cookieService.clearRefreshTokenCookie(response);

        return ResponseEntity.ok(
                new LogoutResponse("Logged out successfully")
        );
    }


    @PostMapping("/change-password")
    public ResponseEntity<LogoutResponse> changePassword(
            @AuthenticationPrincipal Users user,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletResponse response
    ) {

        passwordService.changePassword(
                user.getId(),
                request.getCurrentPassword(),
                request.getNewPassword()
        );

        // Clear the current browser's refresh cookie
        cookieService.clearRefreshTokenCookie(response);

        return ResponseEntity.ok(
                new LogoutResponse(
                        "Password changed successfully. Please login again."
                )
        );
    }

    @PostMapping("/verify-email")
    public ResponseEntity<EmailVerificationResponse> verifyEmail(
            @Valid @RequestBody VerifyEmailOtpRequest request
    ) {

        authService.verifyEmail(request);

        return ResponseEntity.ok(
                new EmailVerificationResponse(
                        "Email verified successfully. You can now log in."
                )
        );
    }


    @PostMapping("/resend-verification-otp/{userId}")
    public ResponseEntity<EmailVerificationResponse> resendOtp(
            @PathVariable UUID userId
    ) {

        authService.resendVerificationOtp(userId);

        return ResponseEntity.ok(
                new EmailVerificationResponse(
                        "A new verification OTP has been sent."
                )
        );
    }

}
