package com.auth.Identra.service.impl;

import com.auth.Identra.dto.OtpProperties;
import com.auth.Identra.exception.*;
import com.auth.Identra.util.OtpHashUtil;
import com.auth.Identra.util.OtpGenerator;

import lombok.RequiredArgsConstructor;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OtpRedisService {

    private final StringRedisTemplate redisTemplate;
    private final OtpProperties otpProperties;

    private String otpKey(UUID userId) {
        return "otp:email:" + userId;
    }

    private String attemptsKey(UUID userId) {
        return "otp:email:attempts:" + userId;
    }

    private String resendKey(UUID userId) {
        return "otp:email:resend:" + userId;
    }

    public String generateAndStore(UUID userId) {

        String resendKey = resendKey(userId);

        Boolean cooldownExists =
                redisTemplate.hasKey(resendKey);

        if (Boolean.TRUE.equals(cooldownExists)) {
            throw new IllegalStateException(
                    "Please wait before requesting another OTP"
            );
        }

        String otp = OtpGenerator.generate();

        String otpHash = OtpHashUtil.hash(
                otp,
                otpProperties.secret()
        );

        Duration expiry = Duration.ofMinutes(
                otpProperties.expirationMinutes()
        );

        redisTemplate.opsForValue().set(
                otpKey(userId),
                otpHash,
                expiry
        );

        redisTemplate.opsForValue().set(
                attemptsKey(userId),
                "0",
                expiry
        );

        redisTemplate.opsForValue().set(
                resendKey,
                "1",
                Duration.ofSeconds(
                        otpProperties.resendCooldownSeconds()
                )
        );

        return otp;
    }

    public boolean verify(UUID userId, String submittedOtp) {

        String storedHash = redisTemplate.opsForValue()
                .get(otpKey(userId));

        if (storedHash == null) {
            return false;
        }

        String attemptsKey = attemptsKey(userId);

        Long attempts = redisTemplate.opsForValue()
                .increment(attemptsKey);

        if (attempts == null ||
                attempts > otpProperties.maxAttempts()) {

            redisTemplate.delete(otpKey(userId));
            redisTemplate.delete(attemptsKey);

            return false;
        }

        String submittedHash = OtpHashUtil.hash(
                submittedOtp,
                otpProperties.secret()
        );

        boolean valid = java.security.MessageDigest.isEqual(
                storedHash.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                ),
                submittedHash.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                )
        );

        if (valid) {
            redisTemplate.delete(otpKey(userId));
            redisTemplate.delete(attemptsKey);
        }

        return valid;
    }

    public void clear(UUID userId) {

        redisTemplate.delete(otpKey(userId));
        redisTemplate.delete(attemptsKey(userId));
        redisTemplate.delete(resendKey(userId));
    }
}