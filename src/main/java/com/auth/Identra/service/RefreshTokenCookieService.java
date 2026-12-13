package com.auth.Identra.service;

import jakarta.servlet.http.HttpServletResponse;

public interface RefreshTokenCookieService {

    void addRefreshTokenCookie(HttpServletResponse response, String refreshToken);

    void clearRefreshTokenCookie(HttpServletResponse response);
}
