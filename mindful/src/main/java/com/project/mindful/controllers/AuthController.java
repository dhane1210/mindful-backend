package com.project.mindful.controllers;

import com.project.mindful.dtos.UserDto;
import com.project.mindful.dtos.UserLoginRequest;
import com.project.mindful.dtos.UserRegisterRequest;
import com.project.mindful.models.User;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.JwtService;
import com.project.mindful.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final UserRepository userRepository;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody UserRegisterRequest request) {
        return ResponseEntity.ok(userService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody UserLoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }



}
