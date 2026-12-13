package com.auth.Identra.service.impl;

import com.auth.Identra.dto.response.UserProfileResponse;
import com.auth.Identra.entity.UserProfile;
import com.auth.Identra.entity.Users;
import com.auth.Identra.exception.ResourceNotFoundException;
import com.auth.Identra.repository.UserRepository;
import com.auth.Identra.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@RequiredArgsConstructor
@Service
public class UserServiceImpl implements UserService, UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public Users getUserById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    @Override
    public Users getUserByIdWithAuthDetails(UUID userId) {
        return userRepository.findByIdWithAuthDetails(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "userProfiles", key = "#p0")
    public UserProfileResponse getMyProfile(UUID userId) {

        Users user = userRepository.findByIdWithProfile(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found")
                );

        UserProfile profile = user.getUserProfile();

        return UserProfileResponse.builder()
                .username(user.getUsername())
                .email(user.getEmail())
                .emailVerified(user.getEmailVerified())
                .firstName(profile.getFirstName())
                .lastName(profile.getLastName())
                .profilePicture(profile.getProfilePicture())
                .phoneNumber(profile.getPhoneNumber())
                .phoneNumberVerified(profile.getPhoneNumberVerified())
                .gender(profile.getGender())
                .build();
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = "userProfiles", key = "#p0")
    public void deleteMyAccount(UUID userId) {

        Users user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found")
                );

        user.setDeletedFlag(true);

        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with this username: " + username));
    }
}
