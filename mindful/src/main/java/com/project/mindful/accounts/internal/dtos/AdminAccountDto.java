package com.project.mindful.accounts.internal.dtos;

import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;

import java.time.Instant;

public record AdminAccountDto(Long id, String username, String email, Role role, UserStatus status, Instant createdAt) {
}
