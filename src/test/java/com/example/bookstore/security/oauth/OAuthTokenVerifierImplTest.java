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

    @Test
    void rejectsNonMockGoogleTokenWhenCredentialsAreNotConfigured() {
        OAuthTokenVerifierImpl verifier = verifierWithGoogleCredentials(
                "mock-google-client-id",
                ""
        );

        assertThrows(
                IllegalStateException.class,
                () -> verifier.verify("real-google-id-token", AuthProvider.GOOGLE)
        );
    }

    @Test
    void rejectsMockGoogleTokenWhenRealClientIdIsConfigured() {
        OAuthTokenVerifierImpl verifier = verifierWithGoogleCredentials(
                "real-client-id.apps.googleusercontent.com",
                ""
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> verifier.verify("mock-attacker@gmail.com", AuthProvider.GOOGLE)
        );
    }

    private OAuthTokenVerifierImpl verifierWithCredentials(String appId, String appSecret) {
        OAuthTokenVerifierImpl verifier = new OAuthTokenVerifierImpl(new ObjectMapper());
        ReflectionTestUtils.setField(verifier, "facebookAppId", appId);
        ReflectionTestUtils.setField(verifier, "facebookAppSecret", appSecret);
        return verifier;
    }

    private OAuthTokenVerifierImpl verifierWithGoogleCredentials(
            String clientId, String clientIds) {
        OAuthTokenVerifierImpl verifier = new OAuthTokenVerifierImpl(new ObjectMapper());
        ReflectionTestUtils.setField(verifier, "googleClientId", clientId);
        ReflectionTestUtils.setField(verifier, "googleClientIds", clientIds);
        return verifier;
    }
}
