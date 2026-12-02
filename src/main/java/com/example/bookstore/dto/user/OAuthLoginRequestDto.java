package com.example.bookstore.dto.user;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;

public record OAuthLoginRequestDto(
        @NotBlank
        @JsonAlias({"idToken", "accessToken", "token"})
        String token
) {
}
