package com.auth.Identra.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.UUID;

@Data
@AllArgsConstructor
public class LoginResponse {

    private UUID userId;
    private String username;
    private String email;
    private String accessToken;
    private String refreshToken;
}
