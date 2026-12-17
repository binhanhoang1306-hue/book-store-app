package com.example.bookstore.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequestDto(
        @NotBlank @Pattern(regexp = "\\d{6}") String token,
        @NotBlank @Size(min = 6, max = 32) String newPassword,
        @NotBlank @Size(min = 6, max = 32) String repeatNewPassword
) {
}
