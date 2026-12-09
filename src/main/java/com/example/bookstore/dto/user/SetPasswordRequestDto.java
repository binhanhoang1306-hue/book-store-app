package com.example.bookstore.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SetPasswordRequestDto(
        @NotBlank @Size(min = 6, max = 32) String password,
        @NotBlank @Size(min = 6, max = 32) String repeatPassword
) {
}
