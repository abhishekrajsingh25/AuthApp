package com.auth.Identra.dto.response;

import java.util.UUID;

public record RegisterResponse(
        UUID id,
        String username,
        String email,
        String message
) {}