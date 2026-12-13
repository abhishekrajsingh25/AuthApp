package com.auth.Identra.service;

import com.auth.Identra.dto.request.LoginRequest;
import com.auth.Identra.dto.request.RegisterRequest;
import com.auth.Identra.dto.request.VerifyEmailOtpRequest;
import com.auth.Identra.dto.response.LoginResponse;
import com.auth.Identra.dto.response.RegisterResponse;
import jakarta.servlet.http.HttpServletRequest;

import java.util.UUID;

public interface AuthService {

    RegisterResponse register(RegisterRequest request);

    LoginResponse login(LoginRequest loginRequest, HttpServletRequest request);

    void verifyEmail(VerifyEmailOtpRequest request);

    void resendVerificationOtp(UUID userId);
}
