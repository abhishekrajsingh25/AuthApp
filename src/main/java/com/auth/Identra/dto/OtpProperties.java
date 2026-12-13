package com.auth.Identra.dto;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.otp")
public record OtpProperties(
        String secret,
        long expirationMinutes,
        int maxAttempts,
        long resendCooldownSeconds
) {}