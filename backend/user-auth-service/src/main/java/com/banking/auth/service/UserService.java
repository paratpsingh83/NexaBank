package com.banking.auth.service;

import com.banking.auth.dto.AuthDtos.*;
import com.banking.auth.dto.UpdateProfileRequest;
import com.banking.auth.entity.User;
import com.banking.auth.exception.ResourceNotFoundException;
import com.banking.auth.kafka.UserEventProducer;
import com.banking.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository    userRepository;
    private final UserEventProducer userEventProducer;

    public UserDto getUserById(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        return toDto(user);
    }

    @Transactional
    public UserDto updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (request.getAddress() != null) user.setAddress(request.getAddress());
        if (request.getCity()    != null) user.setCity(request.getCity());
        if (request.getState()   != null) user.setState(request.getState());
        if (request.getPincode() != null) user.setPincode(request.getPincode());

        User saved = userRepository.save(user);
        userEventProducer.publishKycUpdate(saved);
        return toDto(saved);
    }

    @Transactional
    public String initiateKyc(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        // Auto-verify for local development
        // In production: integrate with UIDAI/NSDL API
        user.setKycStatus(User.KycStatus.VERIFIED);
        userRepository.save(user);

        // Publish Kafka event → notification service will send email
        userEventProducer.publishKycUpdate(user);

        String kycRef = "KYC-" + userId.toString().substring(0, 8).toUpperCase();
        log.info("KYC verified for user {} with ref {}", userId, kycRef);
        return kycRef;
    }

    private UserDto toDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .kycStatus(user.getKycStatus())
                .lastLogin(user.getLastLogin())
                .createdAt(user.getCreatedAt())
                .build();
    }
}