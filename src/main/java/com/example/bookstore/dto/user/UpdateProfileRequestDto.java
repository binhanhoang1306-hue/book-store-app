package com.example.bookstore.dto.user;

import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequestDto(
        @NotBlank String firstName,
        @NotBlank String lastName,
        String phone,
        String shippingAddress
) {
}
