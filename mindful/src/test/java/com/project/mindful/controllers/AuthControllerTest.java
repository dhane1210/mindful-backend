package com.project.mindful.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.accounts.internal.dtos.LoginResponseDto;
import com.project.mindful.accounts.internal.controllers.AuthController;
import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.accounts.internal.dtos.UserLoginRequest;
import com.project.mindful.accounts.internal.dtos.UserRegisterRequest;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.accounts.internal.services.JwtService;
import com.project.mindful.accounts.internal.services.UserService;
import com.project.mindful.accounts.internal.services.impl.UserDetailsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = AuthController.class, excludeAutoConfiguration = SecurityAutoConfiguration.class)
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @MockBean
    private UserRepository userRepository;

    private LoginResponseDto loginResponse;

    @Autowired
    private ObjectMapper objectMapper;

    private UserRegisterRequest registerRequest;
    private UserLoginRequest loginRequest;
    private UserDto userDto;

    @BeforeEach
    void setUp() {
        // Initialize test data matching the provided request format
        registerRequest = new UserRegisterRequest();
        registerRequest.setUsername("tesdddtd2");
        registerRequest.setEmail("testdddd@gmail.com");
        registerRequest.setPassword("1234");
        registerRequest.setRole(Role.USER);

        loginRequest = new UserLoginRequest();
        loginRequest.setEmail("testdddd@gmail.com");
        loginRequest.setPassword("1234");

        userDto = new UserDto();
        userDto.setUsername("tesdddtd2");
        userDto.setEmail("testdddd@gmail.com");
        userDto.setRole(Role.USER);
    }

    @Test
    void testRegister_Success_Returns200() throws Exception {
        // Arrange
        when(userService.register(any(UserRegisterRequest.class))).thenReturn(userDto);

        // Act & Assert
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk());
    }

    @Test
    void testLogin_Success_Returns200() throws Exception {
        // Arrange
        when(userService.login(any(UserLoginRequest.class))).thenReturn(loginResponse);

        // Act & Assert
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk());
    }
}