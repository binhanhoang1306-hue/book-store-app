package com.example.bookstore.security.oauth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.bookstore.model.User.AuthProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class OAuthTokenVerifierImplTest {
    @Test
    void acceptsExplicitMockFacebookTokenWhenUsingMockCredentials() {
        OAuthTokenVerifierImpl verifier = verifierWithCredentials(
                "mock-facebook-app-id",
                "mock-facebook-app-secret"
        );

        OAuthUserInfo userInfo = verifier.verify(
                "mock-facebook-access-token",
                AuthProvider.FACEBOOK
        );

        assertEquals("user_mock-facebook-access-token@facebook.com", userInfo.email());
    }

    @Test
    void rejectsNonMockFacebookTokenWhenCredentialsAreNotConfigured() {
        OAuthTokenVerifierImpl verifier = verifierWithCredentials(
                "mock-facebook-app-id",
                "mock-facebook-app-secret"
        );

        assertThrows(
                IllegalStateException.class,
                () -> verifier.verify("facebook-access-token", AuthProvider.FACEBOOK)
        );
    }

    private OAuthTokenVerifierImpl verifierWithCredentials(String appId, String appSecret) {
        OAuthTokenVerifierImpl verifier = new OAuthTokenVerifierImpl(new ObjectMapper());
        ReflectionTestUtils.setField(verifier, "facebookAppId", appId);
        ReflectionTestUtils.setField(verifier, "facebookAppSecret", appSecret);
        return verifier;
    }
}
