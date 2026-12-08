package com.project.mindful.community.internal.membership;

import com.project.mindful.accounts.AccountLookup.Account;

import java.time.Instant;

public record RosterUserDto(Long id, String username, String role, Instant createdAt) {
    public static RosterUserDto from(Account account) {
        return new RosterUserDto(account.id(), account.displayName(), account.role(), account.createdAt());
    }
}
