package com.nookbook.user.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequestDto(
        @NotBlank String firstName,
        @NotBlank String lastName,
        String shippingAddress,
        String phone
) {}
