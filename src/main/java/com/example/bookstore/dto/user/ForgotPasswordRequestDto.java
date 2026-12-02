package com.example.bookstore.dto.user;

import com.example.bookstore.validation.Email;
import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequestDto(
        @NotBlank @Email String email
) {
}
