package com.nookbook.user.service;

import com.nookbook.user.dto.ChangePasswordRequestDto;
import com.nookbook.user.dto.ForgotPasswordRequestDto;
import com.nookbook.user.dto.ResetPasswordRequestDto;
import com.nookbook.user.dto.UpdateProfileRequestDto;
import com.nookbook.user.dto.UserLoginRequestDto;
import com.nookbook.user.dto.UserLoginResponseDto;
import com.nookbook.user.dto.UserProfileDto;
import com.nookbook.user.dto.UserRegistrationRequestDto;
import com.nookbook.user.dto.UserResponseDto;
import com.nookbook.user.model.PasswordResetToken;
import com.nookbook.user.model.Role;
import com.nookbook.user.model.User;
import com.nookbook.user.repository.PasswordResetTokenRepository;
import com.nookbook.user.repository.RoleRepository;
import com.nookbook.user.repository.UserRepository;
import com.nookbook.user.security.JwtUtil;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final JavaMailSender mailSender;

    public UserLoginResponseDto login(UserLoginRequestDto req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email(), req.password()));
        User user = (User) auth.getPrincipal();
        Set<String> roles = user.getRoles().stream()
                .map(r -> r.getRole().name())
                .collect(Collectors.toSet());
        return new UserLoginResponseDto(jwtUtil.generateToken(user.getEmail(), user.getId(), roles));
    }

    @Transactional
    public UserResponseDto register(UserRegistrationRequestDto req) {
        if (!req.password().equals(req.repeatPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        if (userRepository.existsByEmail(req.email())) {
            throw new IllegalStateException("Email already exists: " + req.email());
        }
        Role userRole = roleRepository.findByRole(Role.RoleName.USER)
                .orElseThrow(() -> new IllegalStateException("USER role not found"));

        User user = new User();
        user.setEmail(req.email());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setFirstName(req.firstName());
        user.setLastName(req.lastName());
        user.setShippingAddress(req.shippingAddress());
        user.setAuthProvider(User.AuthProvider.LOCAL);
        user.setRoles(Set.of(userRole));
        user = userRepository.save(user);

        return new UserResponseDto(
                user.getId(), user.getEmail(), user.getFirstName(),
                user.getLastName(), user.getShippingAddress());
    }

    public UserProfileDto getProfile(Long userId) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return toProfile(u);
    }

    @Transactional
    public UserProfileDto updateProfile(Long userId, UpdateProfileRequestDto req) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        u.setFirstName(req.firstName());
        u.setLastName(req.lastName());
        u.setShippingAddress(req.shippingAddress());
        u.setPhone(req.phone());
        return toProfile(userRepository.save(u));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequestDto req) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (!passwordEncoder.matches(req.oldPassword(), u.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        if (!req.newPassword().equals(req.repeatNewPassword())) {
            throw new IllegalArgumentException("New passwords do not match");
        }
        u.setPassword(passwordEncoder.encode(req.newPassword()));
        userRepository.save(u);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequestDto req) {
        userRepository.findByEmail(req.email()).ifPresent(user -> {
            PasswordResetToken prt = new PasswordResetToken();
            prt.setToken(UUID.randomUUID().toString());
            prt.setUser(user);
            prt.setExpiresAt(LocalDateTime.now().plusMinutes(30));
            tokenRepository.save(prt);
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setTo(user.getEmail());
                msg.setSubject("NookBook - Password Reset");
                msg.setText("Your reset token is: " + prt.getToken());
                mailSender.send(msg);
            } catch (Exception e) {
                log.warn("Could not send email: {}", e.getMessage());
            }
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequestDto req) {
        PasswordResetToken prt = tokenRepository.findByToken(req.token())
                .orElseThrow(() -> new IllegalArgumentException("Invalid token"));
        if (prt.isUsed() || prt.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Token expired or already used");
        }
        User u = prt.getUser();
        u.setPassword(passwordEncoder.encode(req.newPassword()));
        userRepository.save(u);
        prt.setUsed(true);
        tokenRepository.save(prt);
    }

    private UserProfileDto toProfile(User u) {
        return new UserProfileDto(
                u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(),
                u.getShippingAddress(), u.getPhone(), u.getAuthProvider().name());
    }
}
