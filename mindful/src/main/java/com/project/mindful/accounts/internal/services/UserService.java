package com.project.mindful.accounts.internal.services;

import com.project.mindful.accounts.internal.dtos.AdminAccountDto;
import com.project.mindful.accounts.internal.dtos.LoginResponseDto;
import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.accounts.internal.dtos.UserLoginRequest;
import com.project.mindful.accounts.internal.dtos.UserRegisterRequest;
import com.project.mindful.accounts.MentalState;
import com.project.mindful.accounts.internal.enums.UserStatus;

import java.util.List;

public interface UserService {
    UserDto getUserById(Long id);
    String getMentalState(Long id);
    UserDto register(UserRegisterRequest request);
    LoginResponseDto login(UserLoginRequest request);
    void updateMentalState(Long userId, MentalState state);
    UserDto getUserByEmail(String email);
    List<AdminAccountDto> listRegisteredAccounts();
    List<AdminAccountDto> listPendingDoctors();
    AdminAccountDto decidePendingDoctor(Long userId, UserStatus decision);
}
