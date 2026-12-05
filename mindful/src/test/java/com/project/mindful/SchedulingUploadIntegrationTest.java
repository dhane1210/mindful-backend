package com.project.mindful;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.enums.Role;
import com.project.mindful.enums.UserStatus;
import com.project.mindful.models.*;
import com.project.mindful.repositories.*;
import com.project.mindful.services.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"mindful.upload.public-names=approved.png",
        "spring.datasource.hikari.connection-init-sql=SET SESSION innodb_lock_wait_timeout=2"})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class SchedulingUploadIntegrationTest {
    @TempDir static Path temporaryStorage;

    @DynamicPropertySource
    static void temporaryStorage(DynamicPropertyRegistry registry) {
        registry.add("mindful.upload.root", () -> temporaryStorage.toString());
        registry.add("mindful.upload.max-dimension", () -> 16);
    }

    @Autowired javax.sql.DataSource dataSource;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired HospitalRepository hospitals;
    @Autowired CommunityRepository communities;
    @Autowired DoctorHospitalRepository affiliations;
    @Autowired AvailabilitySlotRepository slots;
    @Autowired AppointmentRepository appointments;
    @Autowired PostRepository posts;
    @Value("${mindful.upload.root:uploads}") Path storage;

    @Test
    void concurrentRequestsReserveOnceAndOnlyAssignedDoctorCanRelease() throws Exception {
        User doctor = user(Role.DOCTOR);
        User otherDoctor = user(Role.DOCTOR);
        User first = user(Role.USER);
        User second = user(Role.USER);
        Hospital hospital = hospitals.save(Hospital.builder().name(UUID.randomUUID().toString()).address("Synthetic").build());
        affiliations.save(DoctorHospital.builder().doctor(doctor).hospital(hospital).build());
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        AvailabilitySlot slot = slots.save(AvailabilitySlot.builder().doctor(doctor).hospital(hospital)
                .startTime(start).endTime(start.plusHours(1)).build());
        String body = json.writeValueAsString(Map.of("doctorId", doctor.getId(), "hospitalId", hospital.getId(),
                "availabilitySlotId", slot.getId(), "patientId", otherDoctor.getId()));

        mvc.perform(post("/api/appointments").contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (var lock = connection.prepareStatement("select id from users where id = ? for update")) {
                lock.setLong(1, doctor.getId());
                lock.executeQuery().close();
                mvc.perform(auth(post("/api/appointments").contentType("application/json").content(body), first))
                        .andExpect(status().isServiceUnavailable())
                        .andExpect(header().string("Retry-After", "1"))
                        .andExpect(content().string(""));
            } finally {
                connection.rollback();
            }
        }
        assertTrue(appointments.findByDoctorId(doctor.getId()).isEmpty());
        assertTrue(slots.findById(slot.getId()).orElseThrow().getIsAvailable());
        var pool = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var startRequests = new CountDownLatch(1);
        try {
            var left = pool.submit(() -> bookAtBarrier(first, body, ready, startRequests));
            var right = pool.submit(() -> bookAtBarrier(second, body, ready, startRequests));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            startRequests.countDown();
            assertEquals(List.of(200, 409), List.of(left.get(15, TimeUnit.SECONDS), right.get(15, TimeUnit.SECONDS))
                    .stream().sorted().toList());
        } finally {
            pool.shutdownNow();
        }
        Appointment booked = appointments.findByDoctorId(doctor.getId()).get(0);
        assertTrue(List.of(first.getId(), second.getId()).contains(booked.getUser().getId()));
        assertEquals(1, appointments.findByDoctorId(doctor.getId()).size());
        changeStatus(booked, otherDoctor, "CANCELLED").andExpect(status().isForbidden());
        changeStatus(booked, doctor, "CONFIRMED").andExpect(status().isOk());
        changeStatus(booked, doctor, "COMPLETED").andExpect(status().isConflict());
        changeStatus(booked, doctor, "NO_SHOW").andExpect(status().isConflict());
        assertFalse(slots.findById(slot.getId()).orElseThrow().getIsAvailable());
        changeStatus(booked, doctor, "CANCELLED").andExpect(status().isOk());
        assertNull(appointments.findById(booked.getId()).orElseThrow().getAvailabilitySlot());
        mvc.perform(auth(post("/api/appointments").contentType("application/json").content(body), second))
                .andExpect(status().isOk());
        changeStatus(booked, doctor, "CANCELLED").andExpect(status().isOk());
        assertFalse(slots.findById(slot.getId()).orElseThrow().getIsAvailable());
        assertEquals(2, appointments.findByDoctorId(doctor.getId()).size());
        for (String terminal : List.of("COMPLETED", "NO_SHOW")) {
            LocalDateTime past = LocalDateTime.now().minusDays(1);
            AvailabilitySlot elapsed = slots.save(AvailabilitySlot.builder().doctor(doctor).hospital(hospital)
                    .startTime(past).endTime(past.plusHours(1)).isAvailable(false).build());
            Appointment confirmed = appointments.save(Appointment.builder().doctor(doctor).user(first).hospital(hospital)
                    .availabilitySlot(elapsed).scheduledAt(past)
                    .status(com.project.mindful.enums.AppointmentStatus.CONFIRMED).build());
            changeStatus(confirmed, doctor, terminal).andExpect(status().isOk());
        }
    }

    @Test
    void validatedImagesRequireCommunityAccessAndReplacementRemovesOldFile() throws Exception {
        User creator = user(Role.USER);
        User outsider = user(Role.USER);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdBy(creator).build());
        byte[] png = png(3);
        Files.write(storage.resolve("approved.png"), png);
        try {
            mvc.perform(get("/uploads/approved.png")).andExpect(status().isOk())
                    .andExpect(content().contentType("image/png")).andExpect(header().string("X-Content-Type-Options", "nosniff"));
            Path actual = Files.move(storage.resolve("approved.png"), storage.resolve("actual.png"));
            Files.createSymbolicLink(storage.resolve("approved.png"), actual);
            try {
                mvc.perform(get("/uploads/approved.png")).andExpect(status().isNotFound());
            } finally {
                Files.deleteIfExists(storage.resolve("approved.png"));
                Files.deleteIfExists(actual);
            }
            var dto = new MockMultipartFile("dto", "post.json", "application/json",
                    json.writeValueAsBytes(Map.of("title", "Synthetic", "body", "Synthetic", "communityId", community.getId())));
            var image = new MockMultipartFile("image", "../../spoof.jpg", "text/html", png);
            long before = posts.count();
            mvc.perform(auth(multipart("/api/posts").file(dto).file(image), outsider)).andExpect(status().isForbidden());
            mvc.perform(auth(multipart("/api/posts").file(dto)
                    .file(new MockMultipartFile("image", "spoof.png", "image/png", new byte[]{1, 2})), creator))
                    .andExpect(status().isUnsupportedMediaType());
            mvc.perform(auth(multipart("/api/posts").file(dto).file(new MockMultipartFile(
                    "image", "wide.png", "image/png", png(17))), creator)).andExpect(status().isPayloadTooLarge());
            assertEquals(before, posts.count());
            var created = json.readTree(mvc.perform(auth(multipart("/api/posts").file(dto).file(image), creator))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
            String url = created.path("imageUrl").asText();
            long id = created.path("id").asLong();
            assertTrue(url.matches("/uploads/community/[0-9a-f-]+\\.png"));
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
            mvc.perform(auth(get(url), outsider)).andExpect(status().isForbidden());
            mvc.perform(auth(get(url), creator)).andExpect(status().isOk())
                    .andExpect(content().contentType("image/png"))
                    .andExpect(header().string("Cache-Control", "private, no-store"));
            Path original = storage.resolve(url.substring("/uploads/".length()));
            try (var managed = Files.list(storage.resolve("community"))) {
                assertEquals(1, managed.count());
            }
            var invalid = new MockMultipartFile("dto", "post.json", "application/json",
                    json.writeValueAsBytes(Map.of("title", "x".repeat(121))));
            assertThrows(jakarta.servlet.ServletException.class, () -> mvc.perform(auth(
                    multipart(org.springframework.http.HttpMethod.PUT, "/api/posts/{id}", id)
                            .file(invalid).file(image), creator)));
            assertTrue(Files.exists(original));
            assertEquals(url, posts.findById(id).orElseThrow().getImageUrl());
            try (var managed = Files.list(storage.resolve("community"))) {
                assertEquals(1, managed.count());
            }
            mvc.perform(auth(multipart(org.springframework.http.HttpMethod.PUT, "/api/posts/{id}", id)
                    .file(dto).file(image), creator)).andExpect(status().isOk());
            assertFalse(Files.exists(storage.resolve(url.substring("/uploads/".length()))));
            assertNotEquals(url, posts.findById(id).orElseThrow().getImageUrl());
        } finally {
            Files.deleteIfExists(storage.resolve("approved.png"));
        }
    }

    private int bookAtBarrier(User user, String body, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        assertTrue(start.await(5, TimeUnit.SECONDS));
        return mvc.perform(auth(post("/api/appointments").contentType("application/json").content(body), user))
                .andReturn().getResponse().getStatus();
    }

    private org.springframework.test.web.servlet.ResultActions changeStatus(Appointment appointment, User user, String status)
            throws Exception {
        return mvc.perform(auth(patch("/api/appointments/{id}/status", appointment.getId()).contentType("application/json")
                .content(json.writeValueAsString(Map.of("status", status))), user));
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, User user) {
        return request.header("Authorization", "Bearer " + jwt.generateToken(user));
    }

    private User user(Role role) {
        String name = UUID.randomUUID().toString();
        return users.save(User.builder().username(name).email(name + "@example.test").passwordHash("unused")
                .role(role).status(UserStatus.ACTIVE).build());
    }

    private byte[] png(int width) throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, 3, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }
}
