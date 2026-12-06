package com.project.mindful.accounts.internal.config;

import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@Order(0)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "mindful.admin.enabled", havingValue = "true")
public class AdminUserLoader implements CommandLineRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${MINDFUL_ADMIN_EMAIL:}")
    private String email;

    @Value("${MINDFUL_ADMIN_USERNAME:}")
    private String username;

    @Value("${MINDFUL_ADMIN_PASSWORD:}")
    private String password;

    @Override
    public void run(String... args) {
        if (!email.matches("[^\\s@]+@[^\\s@]+") || email.length() > 100
                || AccountEligibility.LEGACY_ADMIN_EMAIL.equalsIgnoreCase(email)
                || username.isBlank() || username.length() > 50
                || password.trim().length() < 16 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Invalid administrator provisioning configuration");
        }
        if (userRepository.existsByEmail(email) || userRepository.existsByUsername(username)) {
            throw new IllegalStateException("Administrator provisioning identity is already in use");
        }
        userRepository.save(User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build());
    }
}
