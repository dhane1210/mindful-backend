package com.project.mindful.accounts.internal.services;

import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.accounts.internal.dtos.UserLoginRequest;
import com.project.mindful.accounts.internal.dtos.UserRegisterRequest;

public interface AuthService {
    UserDto register(UserRegisterRequest request);
    String login(UserLoginRequest request);
}
