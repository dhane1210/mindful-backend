package com.project.mindful.accounts.internal.controllers;

import com.project.mindful.accounts.internal.dtos.UserDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.project.mindful.accounts.internal.services.UserService;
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
    public ResponseEntity<UserDto> getUser(@PathVariable Long id, Principal principal) {
        return ResponseEntity.ok(requireSelf(id, principal));
    }

    @GetMapping("/{id}/mental-state")
    public ResponseEntity<String> getMentalState(@PathVariable Long id, Principal principal) {
        requireSelf(id, principal);
        return ResponseEntity.ok(userService.getMentalState(id));
    }

    private UserDto requireSelf(Long id, Principal principal) {
        UserDto caller = userService.getUserByEmail(principal.getName());
        if (!id.equals(caller.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return caller;
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> getCurrentUser(Principal principal) {
        String email = principal.getName();
        return ResponseEntity.ok(userService.getUserByEmail(email));
    }


}
