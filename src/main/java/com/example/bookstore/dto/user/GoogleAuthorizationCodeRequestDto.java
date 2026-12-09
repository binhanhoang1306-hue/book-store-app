package com.example.bookstore.dto.user;

import jakarta.validation.constraints.NotBlank;

public record GoogleAuthorizationCodeRequestDto(@NotBlank String code) {
}
