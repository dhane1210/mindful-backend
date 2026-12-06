package com.project.mindful.accounts.internal.dtos;

import com.project.mindful.accounts.internal.enums.MentalState;
import com.project.mindful.accounts.internal.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDto {
    private Long id;
    private String username;
    private String email;
    private Role role;
    private MentalState mentalState;
    private Instant createdAt;
}

