package com.nookbook.user.controller;

import com.nookbook.user.dto.ForgotPasswordRequestDto;
import com.nookbook.user.dto.ResetPasswordRequestDto;
import com.nookbook.user.dto.VerifyPasswordResetCodeRequestDto;
import com.nookbook.user.dto.UserLoginRequestDto;
import com.nookbook.user.dto.UserLoginResponseDto;
import com.nookbook.user.dto.UserRegistrationRequestDto;
import com.nookbook.user.dto.UserResponseDto;
import com.nookbook.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication", description = "Login, Registration, and Password Reset")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserService userService;

    @Operation(summary = "Login with email and password")
    @PostMapping("/login")
    public UserLoginResponseDto login(@RequestBody @Valid UserLoginRequestDto requestDto) {
        return userService.login(requestDto);
    }

    @Operation(summary = "Register a new customer account")
    @PostMapping("/registration")
    public UserResponseDto register(@RequestBody @Valid UserRegistrationRequestDto requestDto) {
        return userService.register(requestDto);
    }

    @Operation(summary = "Request password reset token")
    @PostMapping("/forgot-password")
    public void forgotPassword(@RequestBody @Valid ForgotPasswordRequestDto requestDto) {
        userService.forgotPassword(requestDto);
    }

    @Operation(summary = "Verify password reset code")
    @PostMapping("/verify-password-reset-code")
    public void verifyPasswordResetCode(
            @RequestBody @Valid VerifyPasswordResetCodeRequestDto requestDto) {
        userService.verifyPasswordResetCode(requestDto);
    }

    @Operation(summary = "Reset password using token")
    @PostMapping("/reset-password")
    public void resetPassword(@RequestBody @Valid ResetPasswordRequestDto requestDto) {
        userService.resetPassword(requestDto);
    }
}
