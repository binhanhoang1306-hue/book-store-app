package com.nookbook.user.dto;

import jakarta.validation.constraints.NotBlank;

public record OAuthLoginRequestDto(@NotBlank String token) {}
