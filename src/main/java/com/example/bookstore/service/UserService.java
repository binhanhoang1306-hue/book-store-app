package com.example.bookstore.service;

import com.example.bookstore.dto.user.ChangePasswordRequestDto;
import com.example.bookstore.dto.user.ForgotPasswordRequestDto;
import com.example.bookstore.dto.user.ResetPasswordRequestDto;
import com.example.bookstore.dto.user.UpdateProfileRequestDto;
import com.example.bookstore.dto.user.UserLoginResponseDto;
import com.example.bookstore.dto.user.UserProfileDto;
import com.example.bookstore.dto.user.UserRegistrationRequestDto;
import com.example.bookstore.dto.user.UserResponseDto;
import com.example.bookstore.exception.RegistrationException;
import com.example.bookstore.model.User.AuthProvider;

public interface UserService {
    UserResponseDto register(UserRegistrationRequestDto requestDto)
            throws RegistrationException;

    UserProfileDto getProfile(Long userId);

    UserProfileDto updateProfile(Long userId, UpdateProfileRequestDto requestDto);

    void changePassword(Long userId, ChangePasswordRequestDto requestDto);

    void forgotPassword(ForgotPasswordRequestDto requestDto);

    void resetPassword(ResetPasswordRequestDto requestDto);

    UserLoginResponseDto loginWithOAuth(String token, AuthProvider provider);
}
