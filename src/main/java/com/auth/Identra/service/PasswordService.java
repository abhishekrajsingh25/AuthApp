package com.auth.Identra.service;

import java.util.UUID;

public interface PasswordService {

    void changePassword(UUID userId, String currentPassword, String newPassword);
}
