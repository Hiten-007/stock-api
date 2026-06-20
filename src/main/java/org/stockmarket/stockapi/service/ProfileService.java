package org.stockmarket.stockapi.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.stockmarket.stockapi.dto.request.ChangePasswordRequest;
import org.stockmarket.stockapi.dto.request.UpdateEmailRequest;
import org.stockmarket.stockapi.dto.request.UpdateUsernameRequest;
import org.stockmarket.stockapi.dto.response.UserProfileResponse;
import org.stockmarket.stockapi.entity.User;
import org.stockmarket.stockapi.exception.BadRequestException;
import org.stockmarket.stockapi.exception.ResourceNotFoundException;
import org.stockmarket.stockapi.repository.UserRepository;

/**
 * Handles reading and mutating the *currently authenticated* user's own profile.
 * Every method takes the caller's id (resolved from the JWT by the controller)
 * so a user can never act on someone else's account.
 */
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserProfileResponse getProfile(Long userId) {
        User user = findUserOrThrow(userId);
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateUsername(Long userId, UpdateUsernameRequest request) {
        User user = findUserOrThrow(userId);

        if (userRepository.existsByUsername(request.getUsername())
                && !user.getUsername().equals(request.getUsername())) {
            throw new BadRequestException("This username is already taken");
        }

        user.setUsername(request.getUsername());
        User saved = userRepository.save(user);
        return UserProfileResponse.from(saved);
    }

    @Transactional
    public UserProfileResponse updateEmail(Long userId, UpdateEmailRequest request) {
        User user = findUserOrThrow(userId);

        if (userRepository.existsByEmail(request.getEmail())
                && !user.getEmail().equals(request.getEmail())) {
            throw new BadRequestException("An account with this email already exists");
        }

        user.setEmail(request.getEmail());
        User saved = userRepository.save(user);
        return UserProfileResponse.from(saved);
    }

    @Transactional
    public UserProfileResponse changePassword(Long userId, ChangePasswordRequest request) {
        User user = findUserOrThrow(userId);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        User saved = userRepository.save(user);
        return UserProfileResponse.from(saved);
    }

    // ----------------------------------------------------------------
    // Private helpers
    // ----------------------------------------------------------------

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}