package com.auth.Identra.controller;

import com.auth.Identra.dto.response.UserProfileResponse;
import com.auth.Identra.dto.response.LogoutResponse;
import com.auth.Identra.entity.Users;
import com.auth.Identra.service.UserService;
import com.auth.Identra.service.SessionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final SessionService sessionService;

    // GET MY PROFILE
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMyProfile(
            @AuthenticationPrincipal Users user
    ) {
        return ResponseEntity.ok(
                userService.getMyProfile(user.getId())
        );
    }

    // DELETE MY ACCOUNT
    @DeleteMapping("/me")
    public ResponseEntity<LogoutResponse> deleteMyAccount(
            @AuthenticationPrincipal Users user
    ) {
        userService.deleteMyAccount(user.getId());

        sessionService.logoutAll(user.getId());

        return ResponseEntity.ok(
                new LogoutResponse(
                        "Account deleted successfully"
                )
        );
    }
}
