package com.project.mindful.accounts;

import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AccountLookup {
    private final UserRepository users;

    public Optional<Account> findById(Long id) {
        return users.findById(id).map(AccountLookup::snapshot);
    }

    public Optional<Account> findByEmail(String email) {
        return users.findByEmail(email).map(AccountLookup::snapshot);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Account> lockForScheduling(Long id) {
        return users.lockSchedulingDoctor(id).map(AccountLookup::snapshot);
    }

    private static Account snapshot(User user) {
        return new Account(user.getId(), user.getDisplayUsername(),
                user.getRole() == Role.DOCTOR && user.getStatus() == UserStatus.ACTIVE,
                user.getRole() == null ? null : user.getRole().name(), user.getCreatedAt());
    }

    public record Account(Long id, String displayName, boolean activeDoctor, String role, Instant createdAt) {
        public boolean doctor() {
            return "DOCTOR".equals(role);
        }
    }
}
