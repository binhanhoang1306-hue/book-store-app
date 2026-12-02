package com.example.bookstore.security.oauth;

public record OAuthUserInfo(
        String providerId,
        String email,
        String name,
        String firstName,
        String lastName
) {
}
