package com.example.bookstore.security.oauth;

import com.example.bookstore.exception.UnprocessableEntityException;
import com.example.bookstore.model.User.AuthProvider;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class OAuthTokenVerifierImpl implements OAuthTokenVerifier {
    @Value("${oauth.google.client-id:mock-google-client-id}")
    private String googleClientId;

    @Value("${oauth.google.client-ids:}")
    private String googleClientIds;

    @Value("${oauth.google.client-secret:}")
    private String googleClientSecret;

    @Value("${oauth.facebook.app-id:mock-facebook-app-id}")
    private String facebookAppId;

    @Value("${oauth.facebook.app-secret:mock-facebook-app-secret}")
    private String facebookAppSecret;

    private final RestClient restClient = RestClient.create();
    private final ObjectMapper objectMapper;

    public OAuthTokenVerifierImpl(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public OAuthUserInfo verify(String token, AuthProvider provider) {
        if (provider == AuthProvider.GOOGLE) {
            return verifyGoogle(token);
        } else if (provider == AuthProvider.FACEBOOK) {
            return verifyFacebook(token);
        }
        throw new IllegalArgumentException("Unsupported OAuth provider: " + provider);
    }

    @Override
    public OAuthUserInfo verifyGoogleAuthorizationCode(String code) {
        List<String> audiences = resolveGoogleAudiences();
        String primaryClientId = audiences.isEmpty() ? "" : audiences.get(0);
        if (isMockGoogleConfig(primaryClientId) && code.startsWith("mock-")) {
            return verifyGoogle(code);
        }
        if (isMockGoogleConfig(primaryClientId)
                || googleClientSecret == null
                || googleClientSecret.isBlank()) {
            throw new IllegalStateException(
                    "Google OAuth client ID and client secret must be configured"
            );
        }

        try {
            GoogleTokenResponse tokenResponse = new GoogleAuthorizationCodeTokenRequest(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance(),
                    "https://oauth2.googleapis.com/token",
                    primaryClientId,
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
        List<String> audiences = resolveGoogleAudiences();
        String primaryClientId = audiences.isEmpty() ? "" : audiences.get(0);
        if (token.startsWith("mock-") && isMockGoogleConfig(primaryClientId)) {
            String email = token.contains("@") ? token : "user_" + token + "@gmail.com";
            return new OAuthUserInfo("google_" + token.hashCode(), email,
                    "Google User", "Google", "User");
        }
        if (isMockGoogleConfig(primaryClientId)) {
            throw new IllegalStateException("Google OAuth client ID must be configured");
        }
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(audiences)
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

    @SuppressWarnings("unchecked")
    private OAuthUserInfo verifyFacebook(String token) {
        if (token.startsWith("mock-") && facebookAppId.startsWith("mock")) {
            if ("mock-no-email".equals(token)) {
                throw new UnprocessableEntityException(
                        "Facebook không cung cấp email. Vui lòng cấp quyền truy cập email "
                                + "hoặc đăng ký bằng tài khoản thường."
                );
            }
            String email = token.contains("@") ? token : "user_" + token + "@facebook.com";
            return new OAuthUserInfo("fb_" + token.hashCode(), email,
                    "Facebook User", "Facebook", "User");
        }
        if (facebookAppId.startsWith("mock")
                || facebookAppSecret.startsWith("mock")
                || facebookAppId.isBlank()
                || facebookAppSecret.isBlank()) {
            throw new IllegalStateException(
                    "Facebook App ID and app secret must be configured"
            );
        }
        try {
            String appAccessToken = facebookAppId + "|" + facebookAppSecret;
            Map<String, Object> debugResponse = getFacebookJson(
                    "debug_token",
                    Map.of("input_token", token, "access_token", appAccessToken)
            );
            if (debugResponse == null || !debugResponse.containsKey("data")) {
                throw new IllegalArgumentException("Invalid Facebook token response");
            }
            Map<String, Object> data = (Map<String, Object>) debugResponse.get("data");
            Boolean isValid = (Boolean) data.get("is_valid");
            String appId = String.valueOf(data.get("app_id"));
            if (!Boolean.TRUE.equals(isValid) || !facebookAppId.equals(appId)) {
                throw new IllegalArgumentException("Facebook token is invalid or expired");
            }

            Map<String, Object> meResponse = getFacebookJson(
                    "me",
                    Map.of("fields", "id,name,first_name,last_name,email", "access_token", token)
            );
            if (meResponse == null) {
                throw new IllegalArgumentException("Failed to fetch Facebook user profile");
            }
            String id = (String) meResponse.get("id");
            String email = (String) meResponse.get("email");
            if (email == null || email.isBlank()) {
                throw new UnprocessableEntityException(
                        "Facebook không cung cấp email. Vui lòng cấp quyền truy cập email "
                                + "hoặc đăng ký bằng tài khoản thường."
                );
            }
            String name = (String) meResponse.get("name");
            String firstName = (String) meResponse.get("first_name");
            String lastName = (String) meResponse.get("last_name");
            return new OAuthUserInfo(id, email, name,
                    firstName != null ? firstName : name,
                    lastName != null ? lastName : "");
        } catch (UnprocessableEntityException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to verify Facebook token: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> getFacebookJson(String endpoint, Map<String, String> parameters) {
        UriComponentsBuilder uriBuilder =
                UriComponentsBuilder.fromUriString("https://graph.facebook.com")
                        .pathSegment(endpoint);
        parameters.forEach(uriBuilder::queryParam);
        String uri = uriBuilder.build().encode().toUriString();
        String response = restClient.get()
                .uri(uri)
                .retrieve()
                .body(String.class);
        if (response == null || response.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(response, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid JSON response from Facebook", e);
        }
    }

    private List<String> resolveGoogleAudiences() {
        Set<String> audiences = new LinkedHashSet<>();
        addCommaSeparated(audiences, googleClientId);
        addCommaSeparated(audiences, googleClientIds);
        return new ArrayList<>(audiences);
    }

    private void addCommaSeparated(Set<String> target, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .forEach(target::add);
    }

    private boolean isMockGoogleConfig(String primaryClientId) {
        return primaryClientId.isBlank() || primaryClientId.startsWith("mock");
    }
}
