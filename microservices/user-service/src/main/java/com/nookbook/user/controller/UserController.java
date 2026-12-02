package com.nookbook.user.controller;

import com.nookbook.user.dto.ChangePasswordRequestDto;
import com.nookbook.user.dto.UpdateProfileRequestDto;
import com.nookbook.user.dto.UserProfileDto;
import com.nookbook.user.model.User;
import com.nookbook.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User Profile", description = "Manage authenticated user profile and password")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @Operation(summary = "Get current user profile")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @GetMapping("/me")
    public UserProfileDto getCurrentUser(@AuthenticationPrincipal User user) {
        return userService.getProfile(user.getId());
    }

    @Operation(summary = "Update current user profile")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @PutMapping("/me")
    public UserProfileDto updateProfile(
            @AuthenticationPrincipal User user,
            @RequestBody @Valid UpdateProfileRequestDto requestDto) {
        return userService.updateProfile(user.getId(), requestDto);
    }

    @Operation(summary = "Change password")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @PutMapping("/me/password")
    public void changePassword(
            @AuthenticationPrincipal User user,
            @RequestBody @Valid ChangePasswordRequestDto requestDto) {
        userService.changePassword(user.getId(), requestDto);
    }
}
