package com.project.mindful.accounts.internal.services.impl;

import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.accounts.internal.dtos.UserLoginRequest;
import com.project.mindful.accounts.internal.dtos.UserRegisterRequest;
import com.project.mindful.accounts.internal.services.AuthService;
import com.project.mindful.accounts.internal.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserService userService;

    @Override
    public UserDto register(UserRegisterRequest request) {
        return userService.register(request);
    }

    @Override
    public String login(UserLoginRequest request) {
        return userService.login(request).getToken();
    }
}
