package com.project.mindful;

import com.project.mindful.accounts.internal.enums.Role;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("integration-test")
@Import(MySqlTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class LegacyAdministratorIT {
    private static final String LEGACY_PASSWORD = UUID.randomUUID().toString();

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private JwtService jwt;
    @Autowired private PasswordEncoder encoder;

    @DynamicPropertySource
    static void configureLegacyPassword(DynamicPropertyRegistry registry) {
        registry.add("MINDFUL_ADMIN_LEGACY_PASSWORD", () -> LEGACY_PASSWORD);
    }

    @Test
    void passwordRotationRestoresAccessAndHashChangesInvalidateCachedEligibility() throws Exception {
        User legacy = users.save(User.builder().username(UUID.randomUUID().toString())
                .email("admin@mindful.com").passwordHash(encoder.encode(LEGACY_PASSWORD))
                .role(Role.ADMIN).status(UserStatus.ACTIVE).build());
        try {
            String previousBearer = "Bearer " + jwt.generateToken(legacy);
            login(legacy, LEGACY_PASSWORD, 401);
            adminRequest(previousBearer, 401);

            String replacement = UUID.randomUUID().toString();
            legacy.setPasswordHash(encoder.encode(replacement));
            users.save(legacy);
            login(legacy, LEGACY_PASSWORD, 401);
            login(legacy, replacement, 200);
            String recoveredBearer = "Bearer " + jwt.generateToken(legacy);
            adminRequest(recoveredBearer, 200);
            adminRequest(recoveredBearer, 200);

            legacy.setPasswordHash("invalid-stored-hash");
            users.save(legacy);
            adminRequest(recoveredBearer, 401);

            legacy.setPasswordHash(encoder.encode(LEGACY_PASSWORD));
            users.save(legacy);
            adminRequest(recoveredBearer, 401);
            login(legacy, LEGACY_PASSWORD, 401);
        } finally {
            users.delete(legacy);
        }
    }

    private void login(User user, String password, int expectedStatus) throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(user.getEmail(), password)))
                .andExpect(status().is(expectedStatus));
    }

    private void adminRequest(String bearer, int expectedStatus) throws Exception {
        mvc.perform(get("/api/admin/pending-doctors").header("Authorization", bearer))
                .andExpect(status().is(expectedStatus));
    }
}
