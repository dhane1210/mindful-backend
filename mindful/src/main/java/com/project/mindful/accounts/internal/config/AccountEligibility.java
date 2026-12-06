package com.project.mindful.accounts.internal.config;

import java.util.regex.Pattern;

import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AccountEligibility {
    static final String LEGACY_ADMIN_EMAIL = "admin@mindful.com";

    private static final Pattern BCRYPT_HASH = Pattern.compile("\\$2[aby]?\\$(0[4-9]|[12][0-9]|3[01])\\$[./A-Za-z0-9]{53}");

    private final PasswordEncoder encoder;
    private final String legacyPassword;
    private String verifiedHash;
    private boolean rotated;

    public AccountEligibility(PasswordEncoder encoder,
                              @Value("${MINDFUL_ADMIN_LEGACY_PASSWORD:}") String legacyPassword) {
        this.encoder = encoder;
        this.legacyPassword = legacyPassword;
    }

    public boolean allows(User user) {
        boolean eligible = user.getStatus() == UserStatus.ACTIVE
                || (user.getRole() == Role.USER && user.getStatus() == UserStatus.PENDING);
        if (!eligible) {
            return false;
        }
        if (user.getRole() == Role.ADMIN && LEGACY_ADMIN_EMAIL.equalsIgnoreCase(user.getEmail())) {
            return hasRotatedPassword(user.getPasswordHash());
        }
        return true;
    }

    private synchronized boolean hasRotatedPassword(String hash) {
        if (legacyPassword.isBlank() || hash == null || !BCRYPT_HASH.matcher(hash).matches()) {
            return false;
        }
        if (!hash.equals(verifiedHash)) {
            rotated = !encoder.matches(legacyPassword, hash);
            verifiedHash = hash;
        }
        return rotated;
    }
}
