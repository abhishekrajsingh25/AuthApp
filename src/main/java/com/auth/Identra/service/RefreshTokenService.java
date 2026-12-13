package com.auth.Identra.service;

import com.auth.Identra.dto.request.RefreshTokenRequest;
import com.auth.Identra.dto.response.RefreshRotationResult;

public interface RefreshTokenService {

    RefreshRotationResult rotate(String oldToken);
}