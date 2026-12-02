package com.example.bookstore.dto.user;

import java.util.Set;

public record UserProfileDto(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        String shippingAddress,
        Set<String> roles,
        String authProvider
) {
}
