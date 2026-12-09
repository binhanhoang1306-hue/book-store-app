package com.example.bookstore.controller;

import com.example.bookstore.dto.user.ChangePasswordRequestDto;
import com.example.bookstore.dto.user.GoogleAuthorizationCodeRequestDto;
import com.example.bookstore.dto.user.OAuthLoginRequestDto;
import com.example.bookstore.dto.user.SetPasswordRequestDto;
import com.example.bookstore.dto.user.UpdateProfileRequestDto;
import com.example.bookstore.dto.user.UserAuthMethodsDto;
import com.example.bookstore.dto.user.UserProfileDto;
import com.example.bookstore.model.User;
import com.example.bookstore.model.User.AuthProvider;
import com.example.bookstore.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User Profile management", description = "Endpoints for managing user profile")
@RequiredArgsConstructor
@RestController
@RequestMapping("/users")
public class UserController {
    private final UserService userService;

    @Operation(summary = "Get current user profile", description = "Retrieve current user profile")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @GetMapping("/me")
    public UserProfileDto getCurrentUser(@AuthenticationPrincipal User user) {
        return userService.getProfile(user.getId());
    }

    @Operation(summary = "Update current user profile", description = "Update user personal info")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @PutMapping("/me")
    public UserProfileDto updateProfile(
            @AuthenticationPrincipal User user,
            @RequestBody @Valid UpdateProfileRequestDto requestDto
    ) {
        return userService.updateProfile(user.getId(), requestDto);
    }

    @Operation(summary = "Get linked authentication methods")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @GetMapping("/me/auth-methods")
    public UserAuthMethodsDto getAuthMethods(@AuthenticationPrincipal User user) {
        return userService.getAuthMethods(user.getId());
    }

    @Operation(summary = "Link Google to the current account")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @PostMapping("/me/oauth/google")
    public UserAuthMethodsDto linkGoogle(
            @AuthenticationPrincipal User user,
            @RequestBody @Valid OAuthLoginRequestDto requestDto
    ) {
        return userService.linkOAuth(user.getId(), requestDto.token(), AuthProvider.GOOGLE);
    }

    @Operation(summary = "Link Google authorization code to the current account")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @PostMapping("/me/oauth/google/code")
    public UserAuthMethodsDto linkGoogleAuthorizationCode(
            @AuthenticationPrincipal User user,
            @RequestBody @Valid GoogleAuthorizationCodeRequestDto requestDto
    ) {
        return userService.linkGoogleAuthorizationCode(user.getId(), requestDto.code());
    }

    @Operation(summary = "Link Facebook to the current account")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @PostMapping("/me/oauth/facebook")
    public UserAuthMethodsDto linkFacebook(
            @AuthenticationPrincipal User user,
            @RequestBody @Valid OAuthLoginRequestDto requestDto
    ) {
        return userService.linkOAuth(user.getId(), requestDto.token(), AuthProvider.FACEBOOK);
    }

    @Operation(summary = "Set password for an account without a password")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @PostMapping("/me/password")
    public void setPassword(
            @AuthenticationPrincipal User user,
            @RequestBody @Valid SetPasswordRequestDto requestDto
    ) {
        userService.setPassword(user.getId(), requestDto);
    }

    @Operation(summary = "Change password", description = "Change password for local user")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'USER')")
    @PutMapping("/me/password")
    public void changePassword(
            @AuthenticationPrincipal User user,
            @RequestBody @Valid ChangePasswordRequestDto requestDto
    ) {
        userService.changePassword(user.getId(), requestDto);
    }
}
