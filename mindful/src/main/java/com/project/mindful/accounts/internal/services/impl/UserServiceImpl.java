package com.project.mindful.accounts.internal.services.impl;

import com.project.mindful.accounts.internal.config.AccountEligibility;
import com.project.mindful.accounts.internal.dtos.AdminAccountDto;
import com.project.mindful.accounts.internal.dtos.LoginResponseDto;
import org.springframework.transaction.annotation.Transactional;
import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.accounts.internal.dtos.UserLoginRequest;
import com.project.mindful.accounts.internal.dtos.UserRegisterRequest;
import com.project.mindful.accounts.MentalState;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.DoctorProfile;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.DoctorProfileRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.accounts.internal.services.JwtService;
import com.project.mindful.accounts.internal.services.UserService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccountEligibility accountEligibility;

    @Override
    public UserDto getUserById(Long id) {
        return userRepository.findById(id)
                .map(user -> modelMapper.map(user, UserDto.class))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Override
    public void updateMentalState(Long userId, MentalState state) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.setMentalState(state);
        userRepository.save(user);
    }

    @Override
    public String getMentalState(Long userId) {
        return userRepository.findById(userId)
                .map(user -> user.getMentalState().name())
                .orElse("UNKNOWN");
    }

    @Override
    @Transactional
    public UserDto register(UserRegisterRequest request) {
        Role role = request.getRole() == null ? Role.USER : request.getRole();
        if (role == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid registration");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .status(role == Role.DOCTOR ? UserStatus.PENDING : UserStatus.ACTIVE)
                .build();

        userRepository.save(user);

        // Auto-create doctor profile if DOCTOR
        if (role == Role.DOCTOR) {
            doctorProfileRepository.save(DoctorProfile.builder().user(user).build());
        }

        return modelMapper.map(user, UserDto.class);
    }

    @Override
    public LoginResponseDto login(UserLoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (request.getPassword() == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())
                || !accountEligibility.allows(user)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        String token = jwtService.generateToken(user);
        UserDto userDto = modelMapper.map(user, UserDto.class);

        return new LoginResponseDto(token, userDto);
    }

    @Override
    public UserDto getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(user -> modelMapper.map(user, UserDto.class))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Override
    public List<AdminAccountDto> listRegisteredAccounts() {
        return userRepository.findByRoleInOrderByCreatedAtDescIdDesc(List.of(Role.USER, Role.DOCTOR))
                .stream().map(UserServiceImpl::adminAccount).toList();
    }

    @Override
    public List<AdminAccountDto> listPendingDoctors() {
        return userRepository.findByStatusAndRole(UserStatus.PENDING, Role.DOCTOR)
                .stream().map(UserServiceImpl::adminAccount).toList();
    }

    @Override
    @Transactional
    public AdminAccountDto decidePendingDoctor(Long userId, UserStatus decision) {
        if (decision != UserStatus.ACTIVE && decision != UserStatus.REJECTED) {
            throw new IllegalArgumentException("Unsupported doctor approval decision");
        }
        User doctor = userRepository.lockById(userId)
                .filter(candidate -> candidate.getRole() == Role.DOCTOR)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        if (doctor.getStatus() != UserStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Doctor is no longer pending");
        }

        doctor.setStatus(decision);
        return adminAccount(doctor);
    }

    private static AdminAccountDto adminAccount(User user) {
        return new AdminAccountDto(user.getId(), user.getDisplayUsername(), user.getEmail(),
                user.getRole(), user.getStatus(), user.getCreatedAt());
    }
}
