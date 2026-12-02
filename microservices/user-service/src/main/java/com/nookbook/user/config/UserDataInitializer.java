package com.nookbook.user.config;

import com.nookbook.user.model.Role;
import com.nookbook.user.model.User;
import com.nookbook.user.repository.RoleRepository;
import com.nookbook.user.repository.UserRepository;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserDataInitializer implements CommandLineRunner {
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Role userRole = roleRepository.findByRole(Role.RoleName.USER)
                .orElseGet(() -> {
                    Role r = new Role();
                    r.setRole(Role.RoleName.USER);
                    return roleRepository.save(r);
                });
        Role adminRole = roleRepository.findByRole(Role.RoleName.ADMIN)
                .orElseGet(() -> {
                    Role r = new Role();
                    r.setRole(Role.RoleName.ADMIN);
                    return roleRepository.save(r);
                });

        if (!userRepository.existsByEmail("admin@bookapp.com")) {
            User admin = new User();
            admin.setEmail("admin@bookapp.com");
            admin.setPassword(passwordEncoder.encode("password"));
            admin.setFirstName("Admin");
            admin.setLastName("NookBook");
            admin.setRoles(Set.of(adminRole, userRole));
            userRepository.save(admin);
        }

        if (!userRepository.existsByEmail("user@bookapp.com")) {
            User user = new User();
            user.setEmail("user@bookapp.com");
            user.setPassword(passwordEncoder.encode("password"));
            user.setFirstName("Minh");
            user.setLastName("Nguyen");
            user.setShippingAddress("123 Nguyen Hue, Q1, TP.HCM");
            user.setPhone("0901234567");
            user.setRoles(Set.of(userRole));
            userRepository.save(user);
        }
    }
}
