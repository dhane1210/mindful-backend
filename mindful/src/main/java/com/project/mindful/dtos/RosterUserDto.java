package com.project.mindful.dtos;

import com.project.mindful.enums.Role;
import com.project.mindful.models.User;

import java.time.Instant;

public record RosterUserDto(Long id, String username, Role role, Instant createdAt) {
    public static RosterUserDto from(User user) {
        return new RosterUserDto(user.getId(), user.getDisplayUsername(), user.getRole(), user.getCreatedAt());
    }
}
