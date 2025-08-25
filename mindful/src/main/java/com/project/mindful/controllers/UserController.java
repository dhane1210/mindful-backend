package com.project.mindful.controllers;

import com.project.mindful.dtos.UserDto;
import com.project.mindful.models.User;
import com.project.mindful.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping("/{id}/mental-state")
    public ResponseEntity<String> getMentalState(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getMentalState(id));
    }
    //get logged in user info
    @GetMapping("/me")
    public ResponseEntity<UserDto> getCurrentUser(Principal principal) {
        String email = principal.getName();
        return ResponseEntity.ok(userService.getUserByEmail(email));
    }


}
