package com.project.mindful.services.impl;

import com.project.mindful.dtos.UserDto;
import com.project.mindful.dtos.UserLoginRequest;
import com.project.mindful.dtos.UserRegisterRequest;
import com.project.mindful.enums.BadgeTier;
import com.project.mindful.enums.Role;
import com.project.mindful.enums.UserStatus;
import com.project.mindful.models.DoctorProfile;
import com.project.mindful.models.User;
import com.project.mindful.repositories.DoctorProfileRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.AuthService;
import com.project.mindful.services.JwtService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ModelMapper modelMapper;
    private final DoctorProfileRepository doctorProfileRepository;

    @Override
    public UserDto register(UserRegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        UserStatus initialStatus = (request.getRole() == Role.DOCTOR)
                ? UserStatus.PENDING
                : UserStatus.ACTIVE;

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .status(initialStatus)
                .build();

        User savedUser = userRepository.save(user);
        System.out.println("✅ User registered: " + savedUser.getEmail() + " with role: " + savedUser.getRole());

        // ✅ Create doctor profile using existing system
        if (savedUser.getRole() == Role.DOCTOR) {
            System.out.println("🩺 Creating doctor profile for: " + savedUser.getEmail());

            DoctorProfile doctorProfile = DoctorProfile.builder()
                    .user(savedUser)
                    .licenseNo("PENDING_LICENSE")
                    .specialty("General")
                    .xpPoints(0)
                    .badgeTier(BadgeTier.NOVICE)
                    .totalPoints(0) // ✅ Initialize ranking fields
                    .communitiesCreated(0)
                    .postsCreated(0)
                    .patientsHelped(0)
                    .engagementScore(0)
                    .build();

            doctorProfileRepository.save(doctorProfile);
            System.out.println("📋 Doctor profile created with ID: " + doctorProfile.getId());
        }

        return modelMapper.map(savedUser, UserDto.class);
    }

    @Override
    public String login(UserLoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new RuntimeException("Invalid credentials");
        }

        return jwtService.generateToken(user);
    }
}

