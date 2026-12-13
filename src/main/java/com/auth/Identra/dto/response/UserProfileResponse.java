package com.auth.Identra.dto.response;

import com.auth.Identra.entity.enums.Gender;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {

    private String username;
    private String email;
    private Boolean emailVerified;

    private String firstName;
    private String lastName;
    private String profilePicture;

    private String phoneNumber;
    private Boolean phoneNumberVerified;

    private Gender gender;
}
