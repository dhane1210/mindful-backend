package com.project.mindful.config;

import com.project.mindful.enums.Role;
import com.project.mindful.enums.UserStatus;
import com.project.mindful.models.User;
import com.project.mindful.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminUserLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Check if admin already exists
        if (userRepository.findByEmail("admin@mindful.com").isEmpty()) {
            User admin = User.builder()
                    .username("admin")
                    .email("admin@mindful.com")
                    .passwordHash(passwordEncoder.encode("admin")) // Encrypts the password "admin"
                    .role(Role.ADMIN)
                    .status(UserStatus.ACTIVE) // Admin is active immediately
                    .build();

            userRepository.save(admin);
            System.out.println("✅ Default admin user created: admin@mindful.com / admin");
        }
    }
}