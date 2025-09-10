package com.project.mindful.controllers;

import com.project.mindful.dtos.UserDto;
import com.project.mindful.enums.Role;
import com.project.mindful.enums.UserStatus;
import com.project.mindful.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    // Get all users with PENDING status and DOCTOR role
    @GetMapping("/pending-doctors")
    public ResponseEntity<List<UserDto>> getPendingDoctors() {
        List<UserDto> pendingDoctors = userService.findUsersByStatusAndRole(UserStatus.PENDING, Role.DOCTOR);
        return ResponseEntity.ok(pendingDoctors);
    }

    // Approve a pending doctor
    @PostMapping("/approve-doctor/{userId}")
    public ResponseEntity<UserDto> approveDoctor(@PathVariable Long userId) {
        UserDto approvedDoctor = userService.updateUserStatus(userId, UserStatus.ACTIVE);
        return ResponseEntity.ok(approvedDoctor);
    }

    // Reject a pending doctor
    @PostMapping("/reject-doctor/{userId}")
    public ResponseEntity<UserDto> rejectDoctor(@PathVariable Long userId) {
        UserDto rejectedDoctor = userService.updateUserStatus(userId, UserStatus.REJECTED);
        return ResponseEntity.ok(rejectedDoctor);
    }
}