package com.project.mindful.accounts.internal.controllers;

import com.project.mindful.accounts.internal.dtos.AdminAccountDto;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    @GetMapping("/accounts")
    public List<AdminAccountDto> getRegisteredAccounts() {
        return userService.listRegisteredAccounts();
    }

    @GetMapping("/pending-doctors")
    public ResponseEntity<List<AdminAccountDto>> getPendingDoctors() {
        List<AdminAccountDto> pendingDoctors = userService.listPendingDoctors();
        return ResponseEntity.ok(pendingDoctors);
    }

    @PostMapping("/approve-doctor/{userId}")
    public ResponseEntity<AdminAccountDto> approveDoctor(@PathVariable Long userId) {
        AdminAccountDto approvedDoctor = userService.decidePendingDoctor(userId, UserStatus.ACTIVE);
        return ResponseEntity.ok(approvedDoctor);
    }

    @PostMapping("/reject-doctor/{userId}")
    public ResponseEntity<AdminAccountDto> rejectDoctor(@PathVariable Long userId) {
        AdminAccountDto rejectedDoctor = userService.decidePendingDoctor(userId, UserStatus.REJECTED);
        return ResponseEntity.ok(rejectedDoctor);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Void> decisionError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).build();
    }
}
