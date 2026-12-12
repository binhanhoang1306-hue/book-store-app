package com.example.bookstore.security.oauth;

import com.example.bookstore.model.User.AuthProvider;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import java.util.Collections;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OAuthTokenVerifierImpl implements OAuthTokenVerifier {
    @Value("${oauth.google.client-id:mock-google-client-id}")
    private String googleClientId;

    @Value("${oauth.google.client-secret:}")
    private String googleClientSecret;

    @Override
    public OAuthUserInfo verify(String token, AuthProvider provider) {
        if (provider == AuthProvider.GOOGLE) {
            return verifyGoogle(token);
        }
        throw new IllegalArgumentException("Unsupported OAuth provider: " + provider);
    }

    @Override
    public OAuthUserInfo verifyGoogleAuthorizationCode(String code) {
        if (googleClientId.startsWith("mock") && code.startsWith("mock-")) {
            return verifyGoogle(code);
        }
        if (googleClientId.startsWith("mock") || googleClientSecret.isBlank()) {
            throw new IllegalStateException(
                    "Google OAuth client ID and client secret must be configured"
            );
        }

        try {
            GoogleTokenResponse tokenResponse = new GoogleAuthorizationCodeTokenRequest(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance(),
                    "https://oauth2.googleapis.com/token",
                    googleClientId,
                    googleClientSecret,
                    code,
                    "postmessage"
            ).execute();

            String idToken = tokenResponse.getIdToken();
            if (idToken == null || idToken.isBlank()) {
                throw new IllegalArgumentException(
                        "Google token response did not contain an ID token"
                );
            }
            return verifyGoogle(idToken);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to exchange Google authorization code: " + e.getMessage()
            );
        }
    }

    private OAuthUserInfo verifyGoogle(String token) {
        if (token.startsWith("mock-") || googleClientId.startsWith("mock")) {
            String email = token.contains("@") ? token : "user_" + token + "@gmail.com";
            return new OAuthUserInfo("google_" + token.hashCode(), email,
                    "Google User", "Google", "User");
        }
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(Collections.singletonList(googleClientId))
                    .build();

            GoogleIdToken idToken = verifier.verify(token);
            if (idToken == null) {
                throw new IllegalArgumentException("Invalid Google ID token");
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
                throw new IllegalArgumentException("Google account email is not verified");
            }

            String email = payload.getEmail();
            String name = (String) payload.get("name");
            String givenName = (String) payload.get("given_name");
            String familyName = (String) payload.get("family_name");
            String subject = payload.getSubject();

            return new OAuthUserInfo(subject, email, name,
                    givenName != null ? givenName : name,
                    familyName != null ? familyName : "");
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to verify Google token: " + e.getMessage());
        }
    }
}
