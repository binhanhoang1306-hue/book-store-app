package com.example.bookstore.service.impl;

import com.example.bookstore.dto.user.ChangePasswordRequestDto;
import com.example.bookstore.dto.user.ForgotPasswordRequestDto;
import com.example.bookstore.dto.user.ResetPasswordRequestDto;
import com.example.bookstore.dto.user.SetPasswordRequestDto;
import com.example.bookstore.dto.user.UpdateProfileRequestDto;
import com.example.bookstore.dto.user.UserAuthMethodsDto;
import com.example.bookstore.dto.user.UserLoginResponseDto;
import com.example.bookstore.dto.user.UserProfileDto;
import com.example.bookstore.dto.user.UserRegistrationRequestDto;
import com.example.bookstore.dto.user.UserResponseDto;
import com.example.bookstore.dto.user.VerifyPasswordResetCodeRequestDto;
import com.example.bookstore.exception.EntityNotFoundException;
import com.example.bookstore.exception.RegistrationException;
import com.example.bookstore.mapper.UserMapper;
import com.example.bookstore.model.PasswordResetToken;
import com.example.bookstore.model.Role;
import com.example.bookstore.model.User;
import com.example.bookstore.model.User.AuthProvider;
import com.example.bookstore.model.UserOAuthAccount;
import com.example.bookstore.repository.role.RoleRepository;
import com.example.bookstore.repository.user.PasswordResetTokenRepository;
import com.example.bookstore.repository.user.UserOAuthAccountRepository;
import com.example.bookstore.repository.user.UserRepository;
import com.example.bookstore.security.JwtUtil;
import com.example.bookstore.security.oauth.OAuthTokenVerifier;
import com.example.bookstore.security.oauth.OAuthUserInfo;
import com.example.bookstore.service.ShoppingCartService;
import com.example.bookstore.service.UserService;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

@Slf4j
@RequiredArgsConstructor
@Service
public class UserServiceImpl implements UserService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String EMAILJS_URL = "https://api.emailjs.com/api/v1.0/email/send";

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${spring.mail.username:}")
    private String mailFrom;

    @Value("${emailjs.service-id:}")
    private String emailJsServiceId;

    @Value("${emailjs.template-id:}")
    private String emailJsTemplateId;

    @Value("${emailjs.public-key:}")
    private String emailJsPublicKey;

    @Value("${emailjs.private-key:}")
    private String emailJsPrivateKey;

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final ShoppingCartService shoppingCartService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserOAuthAccountRepository userOAuthAccountRepository;
    private final OAuthTokenVerifier oauthTokenVerifier;
    private final JwtUtil jwtUtil;
    private final Optional<JavaMailSender> mailSender;

    @Transactional
    @Override
    public UserResponseDto register(UserRegistrationRequestDto requestDto)
            throws RegistrationException {
        if (userRepository.existsByEmail(requestDto.getEmail())) {
            throw new RegistrationException(String.format("User with email "
                    + "%s already exists", requestDto.getEmail()));
        }
        User user = userMapper.toModel(requestDto);
        user.setPassword(passwordEncoder.encode(requestDto.getPassword()));
        user.setAuthProvider(AuthProvider.LOCAL);
        Role role = roleRepository.findByRole(Role.RoleName.USER).orElseThrow(
                () -> new EntityNotFoundException("Can't find role USER")
        );
        user.setRoles(Set.of(role));
        userRepository.save(user);
        shoppingCartService.createShoppingCart(user);
        return userMapper.toDto(user);
    }

    @Override
    public UserProfileDto getProfile(Long userId) {
        User user = findUserById(userId);
        return userMapper.toProfileDto(user);
    }

    @Transactional
    @Override
    public UserProfileDto updateProfile(Long userId, UpdateProfileRequestDto requestDto) {
        User user = findUserById(userId);
        user.setFirstName(requestDto.firstName());
        user.setLastName(requestDto.lastName());
        user.setPhone(requestDto.phone());
        user.setShippingAddress(requestDto.shippingAddress());
        userRepository.save(user);
        return userMapper.toProfileDto(user);
    }

    @Transactional(readOnly = true)
    @Override
    public UserAuthMethodsDto getAuthMethods(Long userId) {
        User user = findUserById(userId);
        boolean hasPassword = user.getPassword() != null && !user.getPassword().isBlank();
        Set<String> providers = new HashSet<>();
        if (hasPassword) {
            providers.add(AuthProvider.LOCAL.name());
        }
        userOAuthAccountRepository.findAllByUser_Id(userId).stream()
                .map(account -> account.getProvider().name())
                .forEach(providers::add);
        return new UserAuthMethodsDto(Set.copyOf(providers), hasPassword);
    }

    @Transactional
    @Override
    public UserAuthMethodsDto linkOAuth(Long userId, String token, AuthProvider provider) {
        OAuthUserInfo userInfo = oauthTokenVerifier.verify(token, provider);
        User user = findUserById(userId);
        linkOAuthAccount(user, userInfo, provider);
        return getAuthMethods(userId);
    }

    @Transactional
    @Override
    public UserAuthMethodsDto linkGoogleAuthorizationCode(Long userId, String code) {
        OAuthUserInfo userInfo = oauthTokenVerifier.verifyGoogleAuthorizationCode(code);
        User user = findUserById(userId);
        linkOAuthAccount(user, userInfo, AuthProvider.GOOGLE);
        return getAuthMethods(userId);
    }

    @Transactional
    @Override
    public void setPassword(Long userId, SetPasswordRequestDto requestDto) {
        User user = findUserById(userId);
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            throw new IllegalArgumentException(
                    "Tài khoản đã có mật khẩu. Hãy dùng chức năng đổi mật khẩu."
            );
        }
        if (!requestDto.password().equals(requestDto.repeatPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp");
        }
        user.setPassword(passwordEncoder.encode(requestDto.password()));
        userRepository.save(user);
    }

    @Transactional
    @Override
    public void changePassword(Long userId, ChangePasswordRequestDto requestDto) {
        User user = findUserById(userId);
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new IllegalArgumentException(
                    "Tài khoản chưa thiết lập mật khẩu. Hãy dùng chức năng thiết lập mật khẩu."
            );
        }
        if (!passwordEncoder.matches(requestDto.currentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
        }
        if (!requestDto.newPassword().equals(requestDto.repeatNewPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới và mật khẩu xác nhận không khớp");
        }
        user.setPassword(passwordEncoder.encode(requestDto.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    @Override
    public void forgotPassword(ForgotPasswordRequestDto requestDto) {
        User user = userRepository.findByEmail(requestDto.email()).orElseThrow(
                () -> new EntityNotFoundException(
                        "Không tìm thấy người dùng với email: " + requestDto.email()
                )
        );
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new IllegalArgumentException(
                    "Tài khoản chưa thiết lập mật khẩu. Hãy đăng nhập bằng mạng xã hội trước."
            );
        }

        passwordResetTokenRepository.deleteByUserId(user.getId());
        String token = generatePasswordResetCode();
        PasswordResetToken resetToken = new PasswordResetToken(
                token,
                user,
                LocalDateTime.now().plusMinutes(15)
        );
        passwordResetTokenRepository.save(resetToken);

        if (isEmailJsConfigured()) {
            sendResetCodeViaEmailJs(user, token);
        } else {
            sendResetCodeViaSmtp(user, token);
        }
    }

    @Transactional
    @Override
    public void verifyPasswordResetCode(VerifyPasswordResetCodeRequestDto requestDto) {
        PasswordResetToken resetToken = findValidPasswordResetToken(requestDto.code());
        if (!resetToken.getUser().getEmail().equalsIgnoreCase(requestDto.email())) {
            throw new IllegalArgumentException("Mã xác nhận không hợp lệ hoặc đã hết hạn");
        }
    }

    @Transactional
    @Override
    public void resetPassword(ResetPasswordRequestDto requestDto) {
        PasswordResetToken resetToken = findValidPasswordResetToken(requestDto.token());

        if (!requestDto.newPassword().equals(requestDto.repeatNewPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới và mật khẩu xác nhận không khớp");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(requestDto.newPassword()));
        userRepository.save(user);
        passwordResetTokenRepository.delete(resetToken);
    }

    private String generatePasswordResetCode() {
        String code;
        do {
            code = String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000));
        } while (passwordResetTokenRepository.existsByToken(code));
        return code;
    }

    private PasswordResetToken findValidPasswordResetToken(String code) {
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByToken(code)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Mã xác nhận không hợp lệ hoặc đã hết hạn"
                ));
        if (resetToken.isExpired()) {
            passwordResetTokenRepository.delete(resetToken);
            throw new IllegalArgumentException("Mã xác nhận đã hết hạn");
        }
        return resetToken;
    }

    private boolean isEmailJsConfigured() {
        return !emailJsServiceId.isBlank()
                && !emailJsTemplateId.isBlank()
                && !emailJsPublicKey.isBlank()
                && !emailJsPrivateKey.isBlank();
    }

    private void sendResetCodeViaEmailJs(User user, String token) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> templateParams = Map.of(
                    "to_email", user.getEmail(),
                    "name", user.getFirstName() != null ? user.getFirstName() : "bạn",
                    "otp", token,
                    "subject", "NookBook - Đặt lại mật khẩu"
            );

            Map<String, Object> body = Map.of(
                    "service_id", emailJsServiceId.trim(),
                    "template_id", emailJsTemplateId.trim(),
                    "user_id", emailJsPublicKey.trim(),
                    "accessToken", emailJsPrivateKey.trim(),
                    "template_params", templateParams
            );
            var request = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(EMAILJS_URL, request, String.class);
            log.info("Đã gửi email đặt lại mật khẩu qua EmailJS tới {}", user.getEmail());
        } catch (Exception e) {
            log.warn("Không thể gửi email đặt lại mật khẩu qua EmailJS tới {}: {}",
                    user.getEmail(), e.getMessage());
        }
    }

    private void sendResetCodeViaSmtp(User user, String token) {
        mailSender.ifPresent(sender -> {
            if (sender instanceof JavaMailSenderImpl impl
                    && (impl.getHost() == null || impl.getHost().isBlank())) {
                log.warn("Bỏ qua gửi email đặt lại mật khẩu vì chưa cấu hình SPRING_MAIL_HOST");
                return;
            }
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                if (mailFrom != null && !mailFrom.isBlank()) {
                    message.setFrom(mailFrom.trim());
                } else if (sender instanceof JavaMailSenderImpl impl
                        && impl.getUsername() != null
                        && !impl.getUsername().isBlank()) {
                    message.setFrom(impl.getUsername().trim());
                }
                message.setTo(user.getEmail());
                message.setSubject("NookBook - Đặt lại mật khẩu");
                message.setText("Xin chào,\n\nMã xác nhận đặt lại mật khẩu của bạn là: "
                        + token + "\nMã có hiệu lực trong 15 phút.\n\nTrân trọng,\nNookBook");
                sender.send(message);
            } catch (Exception e) {
                log.warn("Không thể gửi email đặt lại mật khẩu tới {}: {}",
                        user.getEmail(), e.getMessage());
            }
        });
    }

    @Transactional
    @Override
    public UserLoginResponseDto loginWithOAuth(String token, AuthProvider provider) {
        OAuthUserInfo userInfo = oauthTokenVerifier.verify(token, provider);
        return loginWithOAuthUserInfo(userInfo, provider);
    }

    @Transactional
    @Override
    public UserLoginResponseDto loginWithGoogleAuthorizationCode(String code) {
        OAuthUserInfo userInfo = oauthTokenVerifier.verifyGoogleAuthorizationCode(code);
        return loginWithOAuthUserInfo(userInfo, AuthProvider.GOOGLE);
    }

    private UserLoginResponseDto loginWithOAuthUserInfo(
            OAuthUserInfo userInfo, AuthProvider provider) {
        UserOAuthAccount oauthAccount = userOAuthAccountRepository
                .findByProviderAndProviderId(provider, userInfo.providerId())
                .orElse(null);

        User user;
        if (oauthAccount != null) {
            user = oauthAccount.getUser();
        } else {
            Optional<User> existingUserOpt = userRepository.findByEmail(userInfo.email());
            if (existingUserOpt.isPresent()) {
                User existingUser = existingUserOpt.get();
                if (isAdmin(existingUser)) {
                    throw new IllegalArgumentException(
                            "Tài khoản Quản trị viên chỉ có thể đăng nhập bằng email và mật khẩu"
                    );
                }
                throw new IllegalArgumentException(
                        "Email này đã có tài khoản. Hãy đăng nhập bằng phương thức hiện tại, "
                        + "sau đó liên kết mạng xã hội trong mục Tài khoản."
                );
            }
            user = new User();
            user.setEmail(userInfo.email());
            user.setFirstName(userInfo.firstName());
            user.setLastName(userInfo.lastName());
            user.setAuthProvider(provider);
            user.setProviderId(userInfo.providerId());
            user.setPassword(null);

            Role role = roleRepository.findByRole(Role.RoleName.USER).orElseThrow(
                    () -> new EntityNotFoundException("Can't find role USER")
            );
            user.setRoles(Set.of(role));
            userRepository.save(user);
            shoppingCartService.createShoppingCart(user);
            UserOAuthAccount newAccount = new UserOAuthAccount();
            newAccount.setUser(user);
            newAccount.setProvider(provider);
            newAccount.setProviderId(userInfo.providerId());
            userOAuthAccountRepository.save(newAccount);
        }

        if (isAdmin(user)) {
            throw new IllegalArgumentException(
                    "Tài khoản Quản trị viên chỉ có thể đăng nhập bằng email và mật khẩu"
            );
        }

        Set<String> roles = user.getRoles().stream()
                .map(r -> r.getRole().name())
                .collect(Collectors.toSet());

        String jwt = jwtUtil.generateToken(user.getEmail(), user.getId(), roles);
        return new UserLoginResponseDto(jwt, roles);
    }

    private void linkOAuthAccount(User user, OAuthUserInfo userInfo, AuthProvider provider) {
        if (provider == AuthProvider.LOCAL) {
            throw new IllegalArgumentException("Không thể liên kết phương thức đăng nhập này");
        }
        if (isAdmin(user)) {
            throw new IllegalArgumentException(
                    "Tài khoản Quản trị viên chỉ có thể đăng nhập bằng email và mật khẩu"
            );
        }
        if (userInfo.email() == null
                || !user.getEmail().trim().equalsIgnoreCase(userInfo.email().trim())) {
            throw new IllegalArgumentException(
                    "Email của tài khoản mạng xã hội phải trùng với email NookBook."
            );
        }

        Optional<UserOAuthAccount> identity = userOAuthAccountRepository
                .findByProviderAndProviderId(provider, userInfo.providerId());
        if (identity.isPresent()) {
            if (identity.get().getUser().getId().equals(user.getId())) {
                return;
            }
            throw new IllegalArgumentException(
                    "Tài khoản mạng xã hội này đã được liên kết với một tài khoản NookBook khác."
            );
        }

        Optional<UserOAuthAccount> providerAccount = userOAuthAccountRepository
                .findByUser_IdAndProvider(user.getId(), provider);
        if (providerAccount.isPresent()) {
            throw new IllegalArgumentException(
                    "Tài khoản " + provider + " khác đã được liên kết với tài khoản này."
            );
        }

        UserOAuthAccount account = new UserOAuthAccount();
        account.setUser(user);
        account.setProvider(provider);
        account.setProviderId(userInfo.providerId());
        userOAuthAccountRepository.save(account);

        if (user.getAuthProvider() == AuthProvider.LOCAL && user.getProviderId() == null) {
            user.setAuthProvider(provider);
            user.setProviderId(userInfo.providerId());
            userRepository.save(user);
        }
    }

    private boolean isAdmin(User user) {
        return user.getRoles().stream()
                .anyMatch(role -> role.getRole() == Role.RoleName.ADMIN);
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId).orElseThrow(
                () -> new EntityNotFoundException("Can't find user by id: " + userId)
        );
    }
}
    
