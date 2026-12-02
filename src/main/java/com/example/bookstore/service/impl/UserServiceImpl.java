package com.example.bookstore.service.impl;

import com.example.bookstore.dto.user.ChangePasswordRequestDto;
import com.example.bookstore.dto.user.ForgotPasswordRequestDto;
import com.example.bookstore.dto.user.ResetPasswordRequestDto;
import com.example.bookstore.dto.user.UpdateProfileRequestDto;
import com.example.bookstore.dto.user.UserLoginResponseDto;
import com.example.bookstore.dto.user.UserProfileDto;
import com.example.bookstore.dto.user.UserRegistrationRequestDto;
import com.example.bookstore.dto.user.UserResponseDto;
import com.example.bookstore.exception.EntityNotFoundException;
import com.example.bookstore.exception.RegistrationException;
import com.example.bookstore.mapper.UserMapper;
import com.example.bookstore.model.PasswordResetToken;
import com.example.bookstore.model.Role;
import com.example.bookstore.model.User;
import com.example.bookstore.model.User.AuthProvider;
import com.example.bookstore.repository.role.RoleRepository;
import com.example.bookstore.repository.user.PasswordResetTokenRepository;
import com.example.bookstore.repository.user.UserRepository;
import com.example.bookstore.security.JwtUtil;
import com.example.bookstore.security.oauth.OAuthTokenVerifier;
import com.example.bookstore.security.oauth.OAuthUserInfo;
import com.example.bookstore.service.ShoppingCartService;
import com.example.bookstore.service.UserService;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final ShoppingCartService shoppingCartService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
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

    @Transactional
    @Override
    public void changePassword(Long userId, ChangePasswordRequestDto requestDto) {
        User user = findUserById(userId);
        if (user.getAuthProvider() != AuthProvider.LOCAL) {
            throw new IllegalArgumentException(
                    "Tài khoản đăng nhập qua mạng xã hội không thể đổi mật khẩu"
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
        if (user.getAuthProvider() != AuthProvider.LOCAL) {
            throw new IllegalArgumentException(
                    "Tài khoản đăng nhập qua mạng xã hội không hỗ trợ quên mật khẩu"
            );
        }

        passwordResetTokenRepository.deleteByUserId(user.getId());
        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = new PasswordResetToken(
                token,
                user,
                LocalDateTime.now().plusMinutes(15)
        );
        passwordResetTokenRepository.save(resetToken);

        mailSender.ifPresent(sender -> {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(user.getEmail());
                message.setSubject("NookBook - Đặt lại mật khẩu");
                message.setText("Xin chào,\n\nMã đặt lại mật khẩu của bạn là: "
                        + token + "\nToken có hiệu lực trong 15 phút.\n\nTrân trọng,\nNookBook");
                sender.send(message);
            } catch (Exception e) {
                log.warn("Không thể gửi email đặt lại mật khẩu tới {}: {}",
                        user.getEmail(), e.getMessage());
            }
        });
    }

    @Transactional
    @Override
    public void resetPassword(ResetPasswordRequestDto requestDto) {
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByToken(requestDto.token())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Token không hợp lệ hoặc đã hết hạn"
                ));

        if (resetToken.isExpired()) {
            passwordResetTokenRepository.delete(resetToken);
            throw new IllegalArgumentException("Token đã hết hạn");
        }

        if (!requestDto.newPassword().equals(requestDto.repeatNewPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới và mật khẩu xác nhận không khớp");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(requestDto.newPassword()));
        userRepository.save(user);
        passwordResetTokenRepository.delete(resetToken);
    }

    @Transactional
    @Override
    public UserLoginResponseDto loginWithOAuth(String token, AuthProvider provider) {
        OAuthUserInfo userInfo = oauthTokenVerifier.verify(token, provider);

        User user = userRepository.findByAuthProviderAndProviderId(provider, userInfo.providerId())
                .orElse(null);

        if (user == null) {
            Optional<User> existingUserOpt = userRepository.findByEmail(userInfo.email());
            if (existingUserOpt.isPresent()) {
                user = existingUserOpt.get();
                boolean isAdmin = user.getRoles().stream()
                        .anyMatch(r -> r.getRole() == Role.RoleName.ADMIN);
                if (isAdmin) {
                    throw new IllegalArgumentException(
                            "Tài khoản Quản trị viên chỉ có thể đăng nhập bằng email và mật khẩu"
                    );
                }
                user.setAuthProvider(provider);
                user.setProviderId(userInfo.providerId());
                userRepository.save(user);
            } else {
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
            }
        }

        Set<String> roles = user.getRoles().stream()
                .map(r -> r.getRole().name())
                .collect(Collectors.toSet());

        String jwt = jwtUtil.generateToken(user.getEmail(), user.getId(), roles);
        return new UserLoginResponseDto(jwt, roles);
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId).orElseThrow(
                () -> new EntityNotFoundException("Can't find user by id: " + userId)
        );
    }
}
