package com.example.bookstore.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.bookstore.dto.user.ChangePasswordRequestDto;
import com.example.bookstore.dto.user.ForgotPasswordRequestDto;
import com.example.bookstore.dto.user.ResetPasswordRequestDto;
import com.example.bookstore.dto.user.UpdateProfileRequestDto;
import com.example.bookstore.dto.user.UserLoginResponseDto;
import com.example.bookstore.dto.user.UserProfileDto;
import com.example.bookstore.dto.user.UserRegistrationRequestDto;
import com.example.bookstore.dto.user.UserResponseDto;
import com.example.bookstore.dto.user.VerifyPasswordResetCodeRequestDto;
import com.example.bookstore.exception.RegistrationException;
import com.example.bookstore.mapper.UserMapper;
import com.example.bookstore.model.PasswordResetToken;
import com.example.bookstore.model.Role;
import com.example.bookstore.model.User;
import com.example.bookstore.repository.role.RoleRepository;
import com.example.bookstore.repository.user.PasswordResetTokenRepository;
import com.example.bookstore.repository.user.UserOAuthAccountRepository;
import com.example.bookstore.repository.user.UserRepository;
import com.example.bookstore.security.JwtUtil;
import com.example.bookstore.security.oauth.OAuthTokenVerifier;
import com.example.bookstore.security.oauth.OAuthUserInfo;
import com.example.bookstore.service.impl.UserServiceImpl;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private OAuthTokenVerifier oauthTokenVerifier;
    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock
    private UserOAuthAccountRepository userOAuthAccountRepository;
    @Mock
    private ShoppingCartService shoppingCartService;
    @Mock
    private Optional<JavaMailSender> mailSender;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private Role userRole;

    @BeforeEach
    void setUp() {
        userRole = new Role();
        userRole.setId(1L);
        userRole.setRole(Role.RoleName.USER);

        user = new User();
        user.setId(1L);
        user.setEmail("reader@bookapp.com");
        user.setPassword("encodedPassword");
        user.setFirstName("Minh");
        user.setLastName("Anh");
        user.setAuthProvider(User.AuthProvider.LOCAL);
        user.setRoles(new HashSet<>(Collections.singletonList(userRole)));
    }

    @Test
    @DisplayName("Register new user successfully")
    void register_ValidRequest_ReturnsUserDto() throws RegistrationException {
        final UserRegistrationRequestDto requestDto = new UserRegistrationRequestDto();
        requestDto.setEmail("reader@bookapp.com");
        requestDto.setPassword("password123");
        requestDto.setRepeatPassword("password123");
        requestDto.setFirstName("Minh");
        requestDto.setLastName("Anh");

        when(userRepository.existsByEmail(requestDto.getEmail())).thenReturn(false);
        when(userMapper.toModel(requestDto)).thenReturn(user);
        when(passwordEncoder.encode(requestDto.getPassword())).thenReturn("encodedPassword");
        when(roleRepository.findByRole(Role.RoleName.USER)).thenReturn(Optional.of(userRole));
        when(userRepository.save(any(User.class))).thenReturn(user);

        final UserResponseDto responseDto = new UserResponseDto(
                1L, requestDto.getEmail(), "Minh", "Anh", null);
        when(userMapper.toDto(user)).thenReturn(responseDto);

        final UserResponseDto actual = userService.register(requestDto);
        assertNotNull(actual);
        assertEquals(requestDto.getEmail(), actual.email());
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("Update user profile successfully")
    void updateProfile_ValidRequest_ReturnsUpdatedDto() {
        final UpdateProfileRequestDto requestDto = new UpdateProfileRequestDto(
                "Nguyễn", "Bình", "0912345678", "Hà Nội");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        final UserProfileDto profileDto = new UserProfileDto(
                1L, user.getEmail(), "Nguyễn", "Bình", "0912345678", "Hà Nội",
                Set.of("ROLE_USER"), "LOCAL");
        when(userMapper.toProfileDto(user)).thenReturn(profileDto);

        final UserProfileDto actual = userService.updateProfile(1L, requestDto);
        assertNotNull(actual);
        assertEquals("Nguyễn", actual.firstName());
    }

    @Test
    @DisplayName("Change password without an existing password throws IllegalArgumentException")
    void changePassword_AccountWithoutPassword_ThrowsException() {
        user.setAuthProvider(User.AuthProvider.GOOGLE);
        user.setPassword(null);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        final ChangePasswordRequestDto requestDto = new ChangePasswordRequestDto(
                "any", "newpass", "newpass");

        assertThrows(IllegalArgumentException.class, () ->
                userService.changePassword(1L, requestDto));
    }

    @Test
    @DisplayName("Forgot password creates a six-digit verification code")
    void forgotPassword_CreatesSixDigitCode() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordResetTokenRepository.existsByToken(anyString())).thenReturn(false);

        userService.forgotPassword(new ForgotPasswordRequestDto(user.getEmail()));

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenRepository).save(tokenCaptor.capture());
        assertTrue(tokenCaptor.getValue().getToken().matches("\\d{6}"));
    }

    @Test
    @DisplayName("Reset code must belong to the email being verified")
    void verifyPasswordResetCode_WrongEmail_ThrowsException() {
        PasswordResetToken resetToken = new PasswordResetToken(
                "123456", user, LocalDateTime.now().plusMinutes(15));
        when(passwordResetTokenRepository.findByToken("123456"))
                .thenReturn(Optional.of(resetToken));

        assertThrows(IllegalArgumentException.class, () ->
                userService.verifyPasswordResetCode(
                        new VerifyPasswordResetCodeRequestDto("other@bookapp.com", "123456")));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Reset password only succeeds with a valid six-digit code")
    void resetPassword_ValidCode_UpdatesPasswordAndConsumesCode() {
        PasswordResetToken resetToken = new PasswordResetToken(
                "123456", user, LocalDateTime.now().plusMinutes(15));
        when(passwordResetTokenRepository.findByToken("123456"))
                .thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode("newPassword")).thenReturn("encodedNewPassword");

        userService.resetPassword(new ResetPasswordRequestDto(
                "123456", "newPassword", "newPassword"));

        assertEquals("encodedNewPassword", user.getPassword());
        verify(userRepository).save(user);
        verify(passwordResetTokenRepository).delete(resetToken);
    }

    @Test
    @DisplayName("Reset password rejects mismatched confirmation without changing the user")
    void resetPassword_MismatchedPasswords_DoesNotUpdatePassword() {
        PasswordResetToken resetToken = new PasswordResetToken(
                "123456", user, LocalDateTime.now().plusMinutes(15));
        when(passwordResetTokenRepository.findByToken("123456"))
                .thenReturn(Optional.of(resetToken));

        assertThrows(IllegalArgumentException.class, () ->
                userService.resetPassword(new ResetPasswordRequestDto(
                        "123456", "newPassword", "differentPassword")));

        verify(userRepository, never()).save(any(User.class));
        verify(passwordResetTokenRepository, never()).delete(resetToken);
    }

    @Test
    @DisplayName("OAuth Google Login: Create new user if not exists")
    void loginWithOAuth_GoogleNewUser_ReturnsLoginResponse() {
        final OAuthUserInfo oauthInfo = new OAuthUserInfo(
                "google-123", "new@gmail.com", "Google User", "Google", "User");
        when(oauthTokenVerifier.verify("validGoogleIdToken", User.AuthProvider.GOOGLE))
                .thenReturn(oauthInfo);
        when(userOAuthAccountRepository.findByProviderAndProviderId(
                User.AuthProvider.GOOGLE, "google-123")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("new@gmail.com")).thenReturn(Optional.empty());
        when(roleRepository.findByRole(Role.RoleName.USER)).thenReturn(Optional.of(userRole));
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtUtil.generateToken(any(), any(), any())).thenReturn("generatedJwtToken");

        final UserLoginResponseDto response = userService.loginWithOAuth(
                "validGoogleIdToken", User.AuthProvider.GOOGLE);

        assertNotNull(response);
        assertEquals("generatedJwtToken", response.token());
        assertEquals(1, response.roles().size());
        assertEquals("USER", response.roles().iterator().next());
    }

    @Test
    @DisplayName("OAuth Google Login: Reject linking to admin account")
    void loginWithOAuth_MatchesAdminAccount_ThrowsSecurityException() {
        final OAuthUserInfo oauthInfo = new OAuthUserInfo(
                "google-admin", "admin@bookapp.com", "Admin User", "Admin", "User");
        final Role adminRole = new Role();
        adminRole.setRole(Role.RoleName.ADMIN);
        final User adminUser = new User();
        adminUser.setEmail("admin@bookapp.com");
        adminUser.setRoles(Set.of(adminRole));

        when(oauthTokenVerifier.verify("adminToken", User.AuthProvider.GOOGLE))
                .thenReturn(oauthInfo);
        when(userOAuthAccountRepository.findByProviderAndProviderId(
                User.AuthProvider.GOOGLE, "google-admin")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("admin@bookapp.com")).thenReturn(Optional.of(adminUser));

        assertThrows(IllegalArgumentException.class, () ->
                userService.loginWithOAuth("adminToken", User.AuthProvider.GOOGLE));
    }

    @Test
    @DisplayName("OAuth login does not auto-link an existing email account")
    void loginWithOAuth_ExistingEmailRequiresExplicitLink() {
        final OAuthUserInfo oauthInfo = new OAuthUserInfo(
                "google-456", "existing@gmail.com", "Google User", "Google", "User");
        when(oauthTokenVerifier.verify("validGoogleIdToken", User.AuthProvider.GOOGLE))
                .thenReturn(oauthInfo);
        when(userOAuthAccountRepository.findByProviderAndProviderId(
                User.AuthProvider.GOOGLE, "google-456")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("existing@gmail.com")).thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class, () ->
                userService.loginWithOAuth("validGoogleIdToken", User.AuthProvider.GOOGLE));
    }

    @Test
    @DisplayName("Link OAuth provider to the authenticated account")
    void linkOAuth_MatchingEmailSavesProvider() {
        final OAuthUserInfo oauthInfo = new OAuthUserInfo(
                "google-123", user.getEmail(), "Google User", "Google", "User");
        when(oauthTokenVerifier.verify("validGoogleToken", User.AuthProvider.GOOGLE))
                .thenReturn(oauthInfo);
        when(userOAuthAccountRepository.findByProviderAndProviderId(
                User.AuthProvider.GOOGLE, "google-123")).thenReturn(Optional.empty());
        when(userOAuthAccountRepository.findByUser_IdAndProvider(
                user.getId(), User.AuthProvider.GOOGLE)).thenReturn(Optional.empty());
        when(userOAuthAccountRepository.findAllByUser_Id(user.getId()))
                .thenReturn(Collections.emptyList());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        userService.linkOAuth(user.getId(), "validGoogleToken", User.AuthProvider.GOOGLE);

        verify(userOAuthAccountRepository).save(any());
    }
}
