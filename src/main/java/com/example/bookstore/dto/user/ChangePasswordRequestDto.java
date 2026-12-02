package com.example.bookstore.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequestDto(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 6, max = 32) String newPassword,
        @NotBlank @Size(min = 6, max = 32) String repeatNewPassword
) {
}
