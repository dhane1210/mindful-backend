package com.project.mindful.services;

import com.project.mindful.dtos.UserDto;
import com.project.mindful.dtos.UserLoginRequest;
import com.project.mindful.dtos.UserRegisterRequest;

public interface AuthService {
    UserDto register(UserRegisterRequest request);
    String login(UserLoginRequest request);
}
