package org.stockmarket.stockapi.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.stockmarket.stockapi.dto.request.ChangePasswordRequest;
import org.stockmarket.stockapi.dto.request.UpdateEmailRequest;
import org.stockmarket.stockapi.dto.request.UpdateUsernameRequest;
import org.stockmarket.stockapi.dto.response.UserProfileResponse;
import org.stockmarket.stockapi.security.UserPrincipal;
import org.stockmarket.stockapi.service.ProfileService;

@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ResponseEntity<UserProfileResponse> getProfile(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(profileService.getProfile(principal.getId()));
    }

    @PatchMapping("/username")
    public ResponseEntity<UserProfileResponse> updateUsername(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateUsernameRequest request
    ) {
        return ResponseEntity.ok(profileService.updateUsername(principal.getId(), request));
    }

    @PatchMapping("/email")
    public ResponseEntity<UserProfileResponse> updateEmail(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateEmailRequest request
    ) {
        return ResponseEntity.ok(profileService.updateEmail(principal.getId(), request));
    }

    @PatchMapping("/password")
    public ResponseEntity<UserProfileResponse> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        return ResponseEntity.ok(profileService.changePassword(principal.getId(), request));
    }
}