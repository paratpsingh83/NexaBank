package com.banking.auth.service;

import com.banking.auth.dto.AuthDtos.*;
import com.banking.auth.entity.User;
import com.banking.auth.exception.BankingException;
import com.banking.auth.kafka.UserEventProducer;
import com.banking.auth.repository.UserRepository;
import com.banking.auth.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_DURATION_MINUTES = 30;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RedisTemplate<String, String> redisTemplate;
    private final UserEventProducer userEventProducer;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check duplicates
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BankingException("Email already registered: " + request.getEmail());
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new BankingException("Phone number already registered");
        }
        if (request.getPanNumber() != null && userRepository.existsByPanNumber(request.getPanNumber())) {
            throw new BankingException("PAN number already registered");
        }

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .dateOfBirth(request.getDateOfBirth())
                .panNumber(request.getPanNumber())
                .address(request.getAddress())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .role(User.Role.CUSTOMER)
                .status(User.UserStatus.ACTIVE)
                .kycStatus(User.KycStatus.PENDING)
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered: {}", savedUser.getEmail());

        // Publish user registered event to Kafka
        userEventProducer.publishUserRegistered(savedUser);

        String accessToken = jwtUtil.generateAccessToken(savedUser);
        String refreshToken = jwtUtil.generateRefreshToken(savedUser);

        // Store refresh token in Redis
        storeRefreshToken(savedUser.getId(), refreshToken);

        return buildAuthResponse(savedUser, accessToken, refreshToken);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BankingException("Invalid email or password"));

        // Check if account is locked
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new BankingException("Account locked until: " + user.getLockedUntil());
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            handleFailedLogin(user);
            throw new BankingException("Invalid email or password");
        }

        if (user.getStatus() == User.UserStatus.SUSPENDED) {
            throw new BankingException("Account is suspended. Contact support.");
        }

        // Reset failed attempts on successful login
        userRepository.resetFailedLoginAttempts(user.getId());
        userRepository.updateLastLogin(user.getId(), LocalDateTime.now());

        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        storeRefreshToken(user.getId(), refreshToken);

        log.info("User logged in: {}", user.getEmail());
        return buildAuthResponse(user, accessToken, refreshToken);
    }

    public AuthResponse refreshToken(RefreshTokenRequest request) {
        try {
            UUID userId = jwtUtil.getUserIdFromToken(request.getRefreshToken());

            String storedToken = redisTemplate.opsForValue()
                    .get("refresh_token:" + userId);

            if (storedToken == null || !storedToken.equals(request.getRefreshToken())) {
                throw new BankingException("Invalid or expired refresh token");
            }

            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new BankingException("User not found"));

            String newAccessToken = jwtUtil.generateAccessToken(user);
            String newRefreshToken = jwtUtil.generateRefreshToken(user);

            storeRefreshToken(userId, newRefreshToken);

            return buildAuthResponse(user, newAccessToken, newRefreshToken);
        } catch (Exception e) {
            throw new BankingException("Token refresh failed: " + e.getMessage());
        }
    }

    @Transactional
    public void logout(UUID userId) {
        redisTemplate.delete("refresh_token:" + userId);
        log.info("User logged out: {}", userId);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BankingException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BankingException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Invalidate all sessions
        redisTemplate.delete("refresh_token:" + userId);
        log.info("Password changed for user: {}", userId);
    }

    private void handleFailedLogin(User user) {
        userRepository.incrementFailedLoginAttempts(user.getId());
        if (user.getFailedLoginAttempts() + 1 >= MAX_FAILED_ATTEMPTS) {
            LocalDateTime lockUntil = LocalDateTime.now().plusMinutes(LOCK_DURATION_MINUTES);
            userRepository.lockAccount(user.getId(), lockUntil);
            log.warn("Account locked for user: {} until {}", user.getEmail(), lockUntil);
            throw new BankingException("Account locked due to too many failed attempts. Try after " + LOCK_DURATION_MINUTES + " minutes.");
        }
    }

    private void storeRefreshToken(UUID userId, String refreshToken) {
        redisTemplate.opsForValue().set(
                "refresh_token:" + userId,
                refreshToken,
                7, TimeUnit.DAYS
        );
    }

    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken) {
        UserDto userDto = UserDto.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .status(user.getStatus())
                .kycStatus(user.getKycStatus())
                .lastLogin(user.getLastLogin())
                .createdAt(user.getCreatedAt())
                .build();

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getAccessTokenExpiry() / 1000)
                .user(userDto)
                .build();
    }
}
