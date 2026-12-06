package com.project.mindful.accounts.internal.controllers;

import com.project.mindful.accounts.internal.dtos.UserDto;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    @GetMapping("/pending-doctors")
    public ResponseEntity<List<UserDto>> getPendingDoctors() {
        List<UserDto> pendingDoctors = userService.findUsersByStatusAndRole(UserStatus.PENDING, Role.DOCTOR);
        return ResponseEntity.ok(pendingDoctors);
    }

    @PostMapping("/approve-doctor/{userId}")
    public ResponseEntity<UserDto> approveDoctor(@PathVariable Long userId) {
        UserDto approvedDoctor = userService.updateUserStatus(userId, UserStatus.ACTIVE);
        return ResponseEntity.ok(approvedDoctor);
    }

    @PostMapping("/reject-doctor/{userId}")
    public ResponseEntity<UserDto> rejectDoctor(@PathVariable Long userId) {
        UserDto rejectedDoctor = userService.updateUserStatus(userId, UserStatus.REJECTED);
        return ResponseEntity.ok(rejectedDoctor);
    }
}