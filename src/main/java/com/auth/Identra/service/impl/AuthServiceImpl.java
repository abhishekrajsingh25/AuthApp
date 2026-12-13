package com.auth.Identra.service.impl;

import com.auth.Identra.dto.request.LoginRequest;
import com.auth.Identra.dto.request.RegisterRequest;
import com.auth.Identra.dto.request.VerifyEmailOtpRequest;
import com.auth.Identra.dto.response.LoginResponse;
import com.auth.Identra.dto.response.RegisterResponse;
import com.auth.Identra.entity.*;
import com.auth.Identra.exception.EmailNotVerifiedException;
import com.auth.Identra.exception.ResourceAlreadyExistsException;
import com.auth.Identra.exception.ResourceNotFoundException;
import com.auth.Identra.repository.*;
import com.auth.Identra.security.JwtService;
import com.auth.Identra.service.AuthService;
import com.auth.Identra.service.LoginAttemptService;
import com.auth.Identra.service.SessionService;
import com.auth.Identra.util.TokenHashUtil;
import com.auth.Identra.util.UsernameGenerator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final UserCredentialsRepository userCredentialsRepository;
    private final UserSessionsRepository userSessionsRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SessionService sessionService;
    private final LoginAttemptService loginAttemptService;
    private final JwtService jwtService;
    private final RolesRepository rolesRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsernameGenerator usernameGenerator;
    private final OtpRedisService otpRedisService;
    private final EmailService emailService;

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        // Check whether email already exists
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new ResourceAlreadyExistsException("Email already exists");
        }

        // Generate username
        String username = usernameGenerator.generateUsername(
                request.getFirstName(), request.getLastName(), email
        );

        // Create user
        Users user = new Users();

        user.setUsername(username);
        user.setEmail(email);
        user.setEmailVerified(false);
        user.setDeletedFlag(false);

        // Create user profile
        UserProfile profile = new UserProfile();

        profile.setFirstName(request.getFirstName());
        profile.setLastName(request.getLastName());
        profile.setPhoneNumber(request.getPhoneNumber());
        profile.setPhoneNumberVerified(false);
        profile.setGender(request.getGender());

        // IMPORTANT: Set both sides of the relationship
        profile.setUser(user);
        user.setUserProfile(profile);

        // Create user credentials
        UserCredentials credentials = new UserCredentials();

        credentials.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );
        credentials.setPasswordChangedAt(Instant.now());
        credentials.setFailedLoginAttempts(0);
        credentials.setLockedUntil(null);

        // IMPORTANT: Set both sides of the relationship
        credentials.setUser(user);
        user.setUserCredentials(credentials);

        // Assign default USER role
        String registeredRole = "USER";

        Roles role = rolesRepository.findByRole(registeredRole)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Role not found: " + registeredRole)
                );

        user.addRole(role);

        // Save user
        Users savedUser = userRepository.save(user);

        // Send OTP only after successful database commit
        UUID userId = savedUser.getId();
        String destination = savedUser.getEmail();

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {

                String otp = otpRedisService
                        .generateAndStore(userId);

                emailService.sendVerificationOtp(
                        destination,
                        otp
                );
            }
        });

        // Return response
        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                "Registration successful. Verification OTP will be sent to your email."
        );
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest loginRequest, HttpServletRequest request) {

        // 1. Get email or username
        String identifier = loginRequest.getIdentifier()
                .trim();

        // 2. Find user using email or username
        Users user = userRepository
                .findByEmailIgnoreCaseOrUsernameIgnoreCase(
                        identifier,
                        identifier
                )
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid email/username or password"
                        )
                );

        // Reset expired account lock, if applicable
        loginAttemptService.resetExpiredLock(user.getId());

        // Retrieve credentials
        UserCredentials credentials = userCredentialsRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid email/username or password")
                );

        // 5. Reject deleted accounts
        if (Boolean.TRUE.equals(user.getDeletedFlag())) {
            throw new DisabledException("Account is unavailable");
        }

        // 6. Check account lock
        if (!user.isAccountNonLocked()) {
            throw new LockedException(
                    "Your account is temporarily locked"
            );
        }

        // 7. Validate password BEFORE checking email verification
        if (!passwordEncoder.matches(
                loginRequest.getPassword(),
                credentials.getPasswordHash()
        )) {

            loginAttemptService.recordFailedAttempt(credentials);

            throw new BadCredentialsException(
                    "Invalid email/username or password"
            );
        }

        // 8. Check email verification
        if (!Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new EmailNotVerifiedException(
                    user.getId(),
                    "Please verify your email before logging in."
            );
        }


        // Reset failed login attempts
        credentials.setFailedLoginAttempts(0);
        credentials.setLockedUntil(null);

        userCredentialsRepository.save(credentials);

        Instant now = Instant.now();

        // Create session
        UserSessions session = sessionService.createSession(
                user,
                request,
                2
                //subscription.getMaxDevices()
        );

        UserSessions savedSession = userSessionsRepository.save(session);

        // Create refresh token family
        UUID familyId = UUID.randomUUID();

        // Generate JWT refresh token
        String refreshToken = jwtService.generateRefreshToken(
                user,
                savedSession.getId(),
                familyId
        );

        // Save refresh token hash
        RefreshToken refreshTokenEntity = new RefreshToken();

        refreshTokenEntity.setSession(savedSession);
        refreshTokenEntity.setFamilyId(familyId);
        refreshTokenEntity.setTokenHash(
                TokenHashUtil.hash(refreshToken)
        );
        refreshTokenEntity.setExpiresAt(
                jwtService.getExpiration(refreshToken).toInstant()
        );
        refreshTokenEntity.setCreatedAt(now);

        refreshTokenRepository.save(refreshTokenEntity);

        // Generate access token
        String accessToken = jwtService.generateAccessToken(user, savedSession.getId());

        return new LoginResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                accessToken,
                refreshToken
        );
    }

    @Override
    @Transactional
    public void verifyEmail(VerifyEmailOtpRequest request) {

        UUID userId = request.getUserId();

        // 1. Find user
        Users user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found")
                );

        // 2. Reject deleted account
        if (Boolean.TRUE.equals(user.getDeletedFlag())) {
            throw new DisabledException("Account is unavailable");
        }

        // 3. Check whether email is already verified
        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new ResourceAlreadyExistsException(
                    "Email is already verified"
            );
        }

        // 4. Validate OTP using Redis
        boolean valid = otpRedisService.verify(
                userId,
                request.getOtp()
        );

        if (!valid) {
            throw new ResourceNotFoundException(
                    "Invalid or expired OTP"
            );
        }

        // 5. Update PostgreSQL
        user.setEmailVerified(true);

        userRepository.save(user);

        // 6. Clear OTP-related Redis data
        otpRedisService.clear(userId);
    }

    @Override
    @Transactional
    public void resendVerificationOtp(UUID userId) {

        // 1. Find user
        Users user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found")
                );

        // 2. Reject deleted account
        if (Boolean.TRUE.equals(user.getDeletedFlag())) {
            throw new DisabledException("Account is unavailable");
        }

        // 3. Check whether email is already verified
        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new IllegalStateException(
                    "Email is already verified"
            );
        }

        // 4. Generate a fresh OTP and store it in Redis
        String otp = otpRedisService.generateAndStore(userId);

        // 5. Send OTP through Brevo
        emailService.sendVerificationOtp(
                user.getEmail(),
                otp
        );
    }
}
