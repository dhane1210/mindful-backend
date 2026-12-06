package com.project.mindful.accounts.internal.dtos;

import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.models.User;

import java.time.Instant;

public record RosterUserDto(Long id, String username, Role role, Instant createdAt) {
    public static RosterUserDto from(User user) {
        return new RosterUserDto(user.getId(), user.getDisplayUsername(), user.getRole(), user.getCreatedAt());
    }
}
