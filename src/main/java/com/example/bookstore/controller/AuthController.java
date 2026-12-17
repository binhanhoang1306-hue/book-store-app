package com.example.bookstore.controller;

import com.example.bookstore.dto.user.ForgotPasswordRequestDto;
import com.example.bookstore.dto.user.GoogleAuthorizationCodeRequestDto;
import com.example.bookstore.dto.user.OAuthLoginRequestDto;
import com.example.bookstore.dto.user.ResetPasswordRequestDto;
import com.example.bookstore.dto.user.UserLoginRequestDto;
import com.example.bookstore.dto.user.UserLoginResponseDto;
import com.example.bookstore.dto.user.UserRegistrationRequestDto;
import com.example.bookstore.dto.user.UserResponseDto;
import com.example.bookstore.dto.user.VerifyPasswordResetCodeRequestDto;
import com.example.bookstore.exception.RegistrationException;
import com.example.bookstore.model.User.AuthProvider;
import com.example.bookstore.security.AuthenticationService;
import com.example.bookstore.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User authentication")
@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthController {
    private final UserService userService;
    private final AuthenticationService authenticationService;

    @Operation(summary = "login", description = "endpoint for login existing user")
    @PostMapping("/login")
    public UserLoginResponseDto login(
            @RequestBody @Valid UserLoginRequestDto requestDto) {
        return authenticationService.authenticate(requestDto);
    }

    @Operation(summary = "registration", description = "endpoint for creating new user")
    @PostMapping("/registration")
    public UserResponseDto registerUser(
            @RequestBody @Valid UserRegistrationRequestDto requestDto)
            throws RegistrationException {
        return userService.register(requestDto);
    }

    @Operation(summary = "Google OAuth login",
            description = "Login or register with Google ID token")
    @PostMapping("/oauth/google")
    public UserLoginResponseDto loginWithGoogle(
            @RequestBody @Valid OAuthLoginRequestDto requestDto) {
        return userService.loginWithOAuth(requestDto.token(), AuthProvider.GOOGLE);
    }

    @Operation(summary = "Google OAuth code login",
            description = "Exchange a Google authorization code and login")
    @PostMapping("/oauth/google/code")
    public UserLoginResponseDto loginWithGoogleAuthorizationCode(
            @RequestBody @Valid GoogleAuthorizationCodeRequestDto requestDto) {
        return userService.loginWithGoogleAuthorizationCode(requestDto.code());
    }

    @Operation(summary = "Facebook OAuth login",
            description = "Login with Facebook access token")
    @PostMapping("/oauth/facebook")
    public UserLoginResponseDto loginWithFacebook(
            @RequestBody @Valid OAuthLoginRequestDto requestDto) {
        return userService.loginWithOAuth(requestDto.token(), AuthProvider.FACEBOOK);
    }

    @Operation(summary = "Forgot password", description = "Request password reset email")
    @PostMapping("/forgot-password")
    public void forgotPassword(
            @RequestBody @Valid ForgotPasswordRequestDto requestDto) {
        userService.forgotPassword(requestDto);
    }

    @Operation(summary = "Verify password reset code")
    @PostMapping("/verify-password-reset-code")
    public void verifyPasswordResetCode(
            @RequestBody @Valid VerifyPasswordResetCodeRequestDto requestDto) {
        userService.verifyPasswordResetCode(requestDto);
    }

    @Operation(summary = "Reset password", description = "Reset password with token")
    @PostMapping("/reset-password")
    public void resetPassword(
            @RequestBody @Valid ResetPasswordRequestDto requestDto) {
        userService.resetPassword(requestDto);
    }
}
