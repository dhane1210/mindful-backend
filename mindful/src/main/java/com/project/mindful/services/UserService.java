package com.project.mindful.services;

import com.project.mindful.dtos.LoginResponseDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.dtos.UserLoginRequest;
import com.project.mindful.dtos.UserRegisterRequest;
import com.project.mindful.enums.MentalState;
import com.project.mindful.enums.Role;
import com.project.mindful.enums.UserStatus;

import java.util.List;

public interface UserService {
    UserDto getUserById(Long id);
    String getMentalState(Long id);
    UserDto register(UserRegisterRequest request);
    LoginResponseDto login(UserLoginRequest request);
    List<UserDto> getAllUsers();
    void updateMentalState(Long userId, MentalState state);
    UserDto getUserByEmail(String email);

    List<UserDto> findUsersByStatusAndRole(UserStatus status, Role role);
    UserDto updateUserStatus(Long userId, UserStatus newStatus);
}
