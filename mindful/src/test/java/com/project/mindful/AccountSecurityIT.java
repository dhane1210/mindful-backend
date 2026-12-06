package com.project.mindful;

import com.project.mindful.accounts.internal.config.AdminUserLoader;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.repositories.DoctorProfileRepository;
import com.project.mindful.accounts.internal.services.impl.JwtServiceImpl;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import jakarta.servlet.ServletException;
import java.security.SecureRandom;
import java.util.HexFormat;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.accounts.internal.services.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("integration-test")
@Import(MySqlTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(properties = "MINDFUL_ADMIN_LEGACY_PASSWORD=")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class AccountSecurityIT {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private JwtService jwt;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JdbcTemplate jdbc;
    @SpyBean private DoctorProfileRepository profiles;

    @Test
    void provisioningRejectsEitherIdentityCollisionWithoutChangingExistingAccount() {
        String name = UUID.randomUUID().toString();
        String email = name + "@example.test";
        String hash = encoder.encode(UUID.randomUUID().toString());
        User existing = users.save(User.builder().username(name).email(email).passwordHash(hash)
                .role(Role.USER).status(UserStatus.ACTIVE).build());
        try {
            String otherName = UUID.randomUUID().toString();
            String otherEmail = otherName + "@example.test";
            assertThrows(IllegalStateException.class, () -> provision(email, otherName));
            assertThrows(IllegalStateException.class, () -> provision(otherEmail, name));
            User preserved = users.findByEmail(email).orElseThrow();
            assertEquals(existing.getId(), preserved.getId());
            assertEquals(name, jdbc.queryForObject("SELECT username FROM users WHERE id = ?",
                    String.class, existing.getId()));
            assertEquals(Role.USER, preserved.getRole());
            assertEquals(UserStatus.ACTIVE, preserved.getStatus());
            assertTrue(hash.equals(preserved.getPasswordHash()));
            assertFalse(users.existsByEmail(otherEmail));
            assertFalse(users.existsByUsername(otherName));
        } finally {
            users.delete(existing);
        }
    }

    private void provision(String email, String username) {
        AdminUserLoader loader = new AdminUserLoader(users, encoder);
        ReflectionTestUtils.setField(loader, "email", email);
        ReflectionTestUtils.setField(loader, "username", username);
        ReflectionTestUtils.setField(loader, "password", UUID.randomUUID().toString());
        loader.run();
    }

    @Test
    void rotatedSigningKeyRejectsPriorToken() throws Exception {
        String name = UUID.randomUUID().toString();
        User user = users.save(User.builder().username(name).email(name + "@example.test")
                .passwordHash(encoder.encode(UUID.randomUUID().toString()))
                .role(Role.USER).status(UserStatus.ACTIVE).build());
        try {
            byte[] previousKey = new byte[32];
            new SecureRandom().nextBytes(previousKey);
            JwtServiceImpl previousSigner = new JwtServiceImpl();
            ReflectionTestUtils.setField(previousSigner, "secretKeyString", HexFormat.of().formatHex(previousKey));
            previousSigner.init();
            String previousToken = previousSigner.generateToken(user);
            assertTrue(previousSigner.validateToken(previousToken, user));
            mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + previousToken))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + jwt.generateToken(user)))
                    .andExpect(status().isOk());
        } finally {
            users.delete(user);
        }
    }

    @Test
    void doctorProfilePersistenceFailureRollsBackRegistration() {
        String name = UUID.randomUUID().toString();
        String email = name + "@example.test";
        long profileCount = profiles.count();
        doAnswer(invocation -> {
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, email));
            throw new DataIntegrityViolationException("Synthetic doctor profile insert failure");
        }).when(profiles).save(any());
        String registration = """
                {"username":"%s","email":"%s","password":"%s","role":"DOCTOR"}
                """.formatted(name, email, UUID.randomUUID());
        try {
            ServletException failure = assertThrows(ServletException.class,
                    () -> mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content(registration)));
            assertInstanceOf(DataIntegrityViolationException.class, failure.getCause());
            assertFalse(users.existsByEmail(email));
            assertEquals(profileCount, profiles.count());
        } finally {
            users.findByEmail(email).ifPresent(users::delete);
        }
    }

    @Test
    void legacyAccountFailsClosedWithoutCompatibilitySetting() throws Exception {
        String password = UUID.randomUUID().toString();
        User legacy = users.save(User.builder().username(UUID.randomUUID().toString())
                .email("admin@mindful.com").passwordHash(encoder.encode(password))
                .role(Role.ADMIN).status(UserStatus.ACTIVE).build());
        try {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"%s","password":"%s"}
                                    """.formatted(legacy.getEmail(), password)))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get("/api/admin/pending-doctors")
                            .header("Authorization", "Bearer " + jwt.generateToken(legacy)))
                    .andExpect(status().isUnauthorized());
        } finally {
            users.delete(legacy);
        }
    }

    @Test
    void registrationRejectsAdminWithoutSavingAndDefaultsToActiveUser() throws Exception {
        String name = UUID.randomUUID().toString();
        String email = name + "@example.test";
        String registration = """
                {"username":"%s","email":"%s","password":"%s"%s}
                """;
        String password = UUID.randomUUID().toString();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registration.formatted(name, email, password, ",\"role\":\"ADMIN\"")))
                .andExpect(status().isBadRequest());
        assertFalse(users.existsByEmail(email));
        try {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content(registration.formatted(name, email, password, "")))
                    .andExpect(status().isOk());
            User saved = users.findByEmail(email).orElseThrow();
            assertEquals(Role.USER, saved.getRole());
            assertEquals(UserStatus.ACTIVE, saved.getStatus());
        } finally {
            users.findByEmail(email).ifPresent(users::delete);
        }
    }

    @Test
    void issuedTokenUsesCurrentRoleAndStatus() throws Exception {
        String name = UUID.randomUUID().toString();
        User user = users.save(User.builder().username(name).email(name + "@example.test")
                .passwordHash(encoder.encode(UUID.randomUUID().toString()))
                .role(Role.ADMIN).status(UserStatus.ACTIVE).build());
        try {
            String bearer = "Bearer " + jwt.generateToken(user);
            mvc.perform(get("/api/admin/pending-doctors").header("Authorization", bearer))
                    .andExpect(status().isOk());
            user.setRole(Role.USER);
            user.setStatus(UserStatus.PENDING);
            users.save(user);
            mvc.perform(get("/api/admin/pending-doctors").header("Authorization", bearer))
                    .andExpect(status().isForbidden());
            user.setStatus(UserStatus.SUSPENDED);
            users.save(user);
            mvc.perform(get("/api/admin/pending-doctors").header("Authorization", bearer))
                    .andExpect(status().isUnauthorized());
        } finally {
            users.delete(user);
        }
    }

    @Test
    void doctorApprovalControlsLoginAndExistingTokens() throws Exception {
        String name = UUID.randomUUID().toString();
        String password = UUID.randomUUID().toString();
        User doctor = users.save(User.builder().username(name).email(name + "@example.test")
                .passwordHash(encoder.encode(password)).role(Role.DOCTOR).status(UserStatus.PENDING).build());
        String login = """
                {"email":"%s","password":"%s"}
                """.formatted(doctor.getEmail(), password);
        try {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                    .andExpect(status().isUnauthorized());
            doctor.setStatus(UserStatus.ACTIVE);
            users.save(doctor);
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                    .andExpect(status().isOk());
            String bearer = "Bearer " + jwt.generateToken(doctor);
            mvc.perform(get("/api/users/me").header("Authorization", bearer))
                    .andExpect(status().isOk());
            doctor.setStatus(UserStatus.REJECTED);
            users.save(doctor);
            mvc.perform(get("/api/users/me").header("Authorization", bearer))
                    .andExpect(status().isUnauthorized());
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                    .andExpect(status().isUnauthorized());
        } finally {
            users.delete(doctor);
        }
    }

    @Test
    void malformedBearerReturnsUnauthorized() throws Exception {
        mvc.perform(get("/api/admin/pending-doctors").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }
}
