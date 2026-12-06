package com.project.mindful.accounts;

import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.models.DoctorProfile;
import com.project.mindful.accounts.internal.repositories.UserRepository;

import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "mindful.demo.enabled", havingValue = "true")
public class DemoAccounts {
    private static final String LICENSE = "FICTIONAL-MINDFUL-001";
    private static final Identity ROWAN = new Identity("rowan", "Demo Rowan Vale", Role.USER);
    private static final Identity MIRA = new Identity("mira", "Demo Mira Reed", Role.USER);
    private static final Identity DOCTOR = new Identity("doctor", "Demo Dr. Avery Finch", Role.DOCTOR);

    private final EntityManager entities;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String userPassword;
    private final String doctorPassword;

    public DemoAccounts(EntityManager entities, UserRepository users,
                 PasswordEncoder encoder, @Value("${MINDFUL_DEMO_USER_PASSWORD:}") String userPassword,
                 @Value("${MINDFUL_DEMO_DOCTOR_PASSWORD:}") String doctorPassword) {
        this.entities = entities;
        this.users = users;
        this.encoder = encoder;
        this.userPassword = userPassword;
        this.doctorPassword = doctorPassword;
    }

    public Optional<Ids> insertIfAbsent(int existingClinics) {
        var rowan = users.findByEmail(ROWAN.email()).orElse(null);
        var mira = users.findByEmail(MIRA.email()).orElse(null);
        var doctor = users.findByEmail(DOCTOR.email()).orElse(null);
        if (ROWAN.matches(rowan) && MIRA.matches(mira) && DOCTOR.matches(doctor) && existingClinics == 1) {
            DoctorProfile profile = entities.find(DoctorProfile.class, doctor.getId());
            if (profile != null && LICENSE.equals(profile.getLicenseNo())) {
                return Optional.empty();
            }
        }

        if (rowan != null || mira != null || doctor != null || existingClinics != 0
                || List.of(ROWAN, MIRA, DOCTOR).stream().anyMatch(identity -> users.existsByUsername(identity.name()))) {
            throw new IllegalStateException("Demo fixture identities conflict. Verify and reset the disposable demo database.");
        }

        validatePassword(userPassword);
        validatePassword(doctorPassword);
        rowan = createUser(ROWAN, userPassword);
        mira = createUser(MIRA, userPassword);
        doctor = createUser(DOCTOR, doctorPassword);
        entities.persist(DoctorProfile.builder().user(doctor).licenseNo(LICENSE).specialty("Counseling psychology").build());

        return Optional.of(new Ids(rowan.getId(), mira.getId(), doctor.getId()));
    }

    public record Ids(Long rowan, Long mira, Long doctor) {}

    private User createUser(Identity identity, String password) {
        return users.save(User.builder().username(identity.name()).email(identity.email())
                .role(identity.role()).status(UserStatus.ACTIVE).passwordHash(encoder.encode(password)).build());
    }

    private void validatePassword(String password) {
        if (password.trim().length() < 16 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Demo passwords require at least 16 non-padding characters and at most 72 UTF-8 bytes");
        }
    }

    private record Identity(String localPart, String name, Role role) {
        String email() {
            return localPart + "@mindful-demo.test";
        }

        boolean matches(User user) {
            return user != null && email().equals(user.getEmail()) && name.equals(user.getDisplayUsername())
                    && role == user.getRole();
        }
    }
}
