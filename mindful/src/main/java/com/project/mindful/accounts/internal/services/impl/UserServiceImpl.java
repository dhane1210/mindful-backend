package com.project.mindful.accounts.internal.services.impl;

import com.project.mindful.accounts.internal.config.AccountEligibility;
import com.project.mindful.accounts.internal.dtos.LoginResponseDto;
import org.springframework.transaction.annotation.Transactional;
import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.accounts.internal.dtos.UserLoginRequest;
import com.project.mindful.accounts.internal.dtos.UserRegisterRequest;
import com.project.mindful.accounts.internal.enums.MentalState;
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
import java.util.stream.Collectors;

import static com.project.mindful.accounts.internal.enums.BadgeTier.NOVICE;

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
    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(user -> modelMapper.map(user, UserDto.class))
                .toList();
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
            DoctorProfile profile = DoctorProfile.builder()
                    .user(user)
                    .licenseNo("TBD") // default placeholder
                    .specialty("General")
                    .xpPoints(0)
                    .badgeTier(NOVICE)
                    .build();

            doctorProfileRepository.save(profile);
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
    public List<UserDto> findUsersByStatusAndRole(UserStatus status, Role role) {
        List<User> users = userRepository.findByStatusAndRole(status, role);
        return users.stream()
                .map(user -> modelMapper.map(user, UserDto.class))
                .collect(Collectors.toList());
    }

    @Override
    public UserDto updateUserStatus(Long userId, UserStatus newStatus) {
        User user = userRepository.findById(userId)
                .filter(candidate -> candidate.getRole() == Role.DOCTOR)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));

        user.setStatus(newStatus);
        User updatedUser = userRepository.save(user);

        return modelMapper.map(updatedUser, UserDto.class);
    }

}
