package com.project.mindful.accounts.internal.dtos;

import com.project.mindful.accounts.internal.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRegisterRequest {
    private String username;
    private String email;
    private String password;
    private Role role;  // Add enum field
}
