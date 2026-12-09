package com.example.bookstore.security.oauth;

import com.example.bookstore.model.User.AuthProvider;

public interface OAuthTokenVerifier {
    OAuthUserInfo verify(String token, AuthProvider provider);

    OAuthUserInfo verifyGoogleAuthorizationCode(String code);
}
