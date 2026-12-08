package com.project.mindful;

import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.accounts.internal.services.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("integration-test")
@Import(MySqlTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class AdminWorkspaceIT {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private JwtService jwt;
    @Autowired private ObjectMapper json;
    @LocalServerPort private int port;

    @Test
    void onlyAdministratorCanReadAndDecideAndResponsesContainOnlyDirectoryFields() throws Exception {
        User admin = user(Role.ADMIN, UserStatus.ACTIVE);
        User patient = user(Role.USER, UserStatus.ACTIVE);
        User doctor = user(Role.DOCTOR, UserStatus.ACTIVE);
        User pending = user(Role.DOCTOR, UserStatus.PENDING);
        for (String path : new String[]{"/api/admin/accounts", "/api/admin/pending-doctors"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            for (User caller : new User[]{patient, doctor}) {
                mvc.perform(get(path).header("Authorization", bearer(caller))).andExpect(status().isForbidden());
            }
            var result = mvc.perform(get(path).header("Authorization", bearer(admin))).andExpect(status().isOk()).andReturn();
            var rows = json.readTree(result.getResponse().getContentAsString());
            boolean directory = path.endsWith("/accounts");
            var matched = new TreeSet<Long>();
            Set<Long> expected = directory ? Set.of(patient.getId(), doctor.getId(), pending.getId()) : Set.of(pending.getId());
            for (var row : rows) {
                long rowId = row.get("id").asLong();
                if (expected.contains(rowId)) {
                    matched.add(rowId);
                }
                assertNotEquals(admin.getId().longValue(), rowId);
                var fields = new TreeSet<String>();
                row.fieldNames().forEachRemaining(fields::add);
                assertEquals(Set.of("id", "username", "email", "role", "status", "createdAt"), fields);
                if (rowId == pending.getId()) {
                    assertEquals(pending.getDisplayUsername(), row.get("username").asText());
                }
                if (!directory) {
                    assertEquals("PENDING", row.get("status").asText());
                    assertEquals("DOCTOR", row.get("role").asText());
                }
            }
            assertEquals(expected, matched);
        }

        for (String action : new String[]{"approve", "reject"}) {
            var path = "/api/admin/" + action + "-doctor/{id}";
            mvc.perform(post(path, pending.getId())).andExpect(status().isUnauthorized());
            for (User caller : new User[]{patient, doctor}) {
                mvc.perform(post(path, pending.getId()).header("Authorization", bearer(caller))).andExpect(status().isForbidden());
            }
        }
        assertEquals(UserStatus.PENDING, users.findById(pending.getId()).orElseThrow().getStatus());
        mvc.perform(post("/api/admin/approve-doctor/{id}", patient.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
        var approved = mvc.perform(post("/api/admin/approve-doctor/{id}", pending.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andReturn();
        var row = json.readTree(approved.getResponse().getContentAsString());
        var fields = new TreeSet<String>();
        row.fieldNames().forEachRemaining(fields::add);
        assertEquals(Set.of("id", "username", "email", "role", "status", "createdAt"), fields);
        assertEquals("ACTIVE", row.get("status").asText());
        mvc.perform(post("/api/admin/reject-doctor/{id}", pending.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
        assertEquals(UserStatus.ACTIVE, users.findById(pending.getId()).orElseThrow().getStatus());
        assertEquals(403, httpStatus("GET", "/api/admin/accounts", patient));
        assertEquals(403, httpStatus("POST", "/api/admin/approve-doctor/" + pending.getId(), doctor));
        assertEquals(409, httpStatus("POST", "/api/admin/reject-doctor/" + pending.getId(), admin));
    }

    @Test
    void concurrentOpposingDecisionsCommitExactlyOneTransition() throws Exception {
        User admin = user(Role.ADMIN, UserStatus.ACTIVE);
        User pending = user(Role.DOCTOR, UserStatus.PENDING);
        String token = bearer(admin);
        var start = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var approve = executor.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return mvc.perform(post("/api/admin/approve-doctor/{id}", pending.getId()).header("Authorization", token))
                        .andReturn().getResponse().getStatus();
            });
            var reject = executor.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return mvc.perform(post("/api/admin/reject-doctor/{id}", pending.getId()).header("Authorization", token))
                        .andReturn().getResponse().getStatus();
            });
            int approvalStatus = approve.get(20, TimeUnit.SECONDS);
            assertEquals(Set.of(200, 409), Set.of(approvalStatus, reject.get(20, TimeUnit.SECONDS)));
            assertEquals(approvalStatus == 200 ? UserStatus.ACTIVE : UserStatus.REJECTED,
                    users.findById(pending.getId()).orElseThrow().getStatus());
        } finally {
            executor.shutdownNow();
        }
    }

    private int httpStatus(String method, String path, User caller) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", bearer(caller))
                .method(method, HttpRequest.BodyPublishers.noBody())
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private User user(Role role, UserStatus status) {
        String name = UUID.randomUUID().toString();
        return users.save(User.builder().username(name).email(name + "@example.test").role(role)
                .status(status).passwordHash("unused-synthetic-hash").build());
    }

    private String bearer(User user) {
        return "Bearer " + jwt.generateToken(user);
    }
}
