package com.auth.Identra.service;

import com.auth.Identra.dto.response.UserProfileResponse;
import com.auth.Identra.entity.Users;

import java.util.UUID;

public interface UserService {

    Users getUserById(UUID id);

    Users getUserByIdWithAuthDetails(UUID userId);

    UserProfileResponse getMyProfile(UUID userId);

    void deleteMyAccount(UUID userId);
}
