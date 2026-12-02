package com.nookbook.user.dto;

public record UserProfileDto(
        Long id,
        String email,
        String firstName,
        String lastName,
        String shippingAddress,
        String phone,
        String authProvider
) {}
