package com.project.mindful;

import com.project.mindful.community.internal.discussion.PostRepository;

import com.project.mindful.community.internal.discussion.Post;

import com.project.mindful.community.internal.membership.CommunityRepository;

import com.project.mindful.community.internal.membership.Community;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.models.*;
import com.project.mindful.scheduling.internal.models.Appointment;
import com.project.mindful.scheduling.internal.models.AvailabilitySlot;
import com.project.mindful.scheduling.internal.models.DoctorHospital;
import com.project.mindful.scheduling.internal.models.Hospital;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.repositories.*;
import com.project.mindful.scheduling.internal.repositories.AppointmentRepository;
import com.project.mindful.scheduling.internal.repositories.AvailabilitySlotRepository;
import com.project.mindful.scheduling.internal.repositories.DoctorHospitalRepository;
import com.project.mindful.scheduling.internal.repositories.HospitalRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.accounts.internal.services.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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

@ActiveProfiles("integration-test")
@Import(MySqlTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"mindful.upload.public-names=approved.png", "mindful.upload.request-bytes=262144",
        "spring.datasource.hikari.connection-init-sql=SET SESSION innodb_lock_wait_timeout=2"})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class SchedulingUploadIT {
    @TempDir static Path temporaryStorage;

    @DynamicPropertySource
    static void temporaryStorage(DynamicPropertyRegistry registry) {
        registry.add("mindful.upload.root", () -> temporaryStorage.toString());
        registry.add("mindful.upload.max-dimension", () -> 16);
    }

    @Autowired javax.sql.DataSource dataSource;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
    @org.springframework.boot.test.web.server.LocalServerPort int port;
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
        affiliations.save(DoctorHospital.builder().doctorId(doctor.getId()).hospital(hospital).build());
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        AvailabilitySlot slot = slots.save(AvailabilitySlot.builder().doctorId(doctor.getId()).hospital(hospital)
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
        assertTrue(List.of(first.getId(), second.getId()).contains(booked.getUserId()));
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
        Appointment current = appointments.findByDoctorId(doctor.getId()).stream()
                .filter(appointment -> appointment.getAvailabilitySlot() != null).findFirst().orElseThrow();
        var race = Executors.newFixedThreadPool(2);
        var raceReady = new CountDownLatch(2);
        var raceStart = new CountDownLatch(1);
        try {
            var cancellation = race.submit(() -> {
                raceReady.countDown();
                assertTrue(raceStart.await(5, TimeUnit.SECONDS));
                return changeStatus(current, doctor, "CANCELLED").andReturn().getResponse().getStatus();
            });
            var booking = race.submit(() -> bookAtBarrier(first, body, raceReady, raceStart));
            assertTrue(raceReady.await(5, TimeUnit.SECONDS));
            raceStart.countDown();
            assertEquals(200, cancellation.get(15, TimeUnit.SECONDS));
            int bookingStatus = booking.get(15, TimeUnit.SECONDS);
            assertTrue(bookingStatus == 200 || bookingStatus == 409);
            if (bookingStatus == 409) {
                assertTrue(slots.findById(slot.getId()).orElseThrow().getIsAvailable());
                mvc.perform(auth(post("/api/appointments").contentType("application/json").content(body), first))
                        .andExpect(status().isOk());
            }
            assertEquals(1L, appointments.findByDoctorId(doctor.getId()).stream()
                    .filter(appointment -> appointment.getAvailabilitySlot() != null).count());
            assertFalse(slots.findById(slot.getId()).orElseThrow().getIsAvailable());
        } finally {
            race.shutdownNow();
        }
        for (String terminal : List.of("COMPLETED", "NO_SHOW")) {
            LocalDateTime past = LocalDateTime.now().minusDays(1);
            AvailabilitySlot elapsed = slots.save(AvailabilitySlot.builder().doctorId(doctor.getId()).hospital(hospital)
                    .startTime(past).endTime(past.plusHours(1)).isAvailable(false).build());
            Appointment confirmed = appointments.save(Appointment.builder().doctorId(doctor.getId()).userId(first.getId()).hospital(hospital)
                    .availabilitySlot(elapsed).scheduledAt(past)
                    .status(com.project.mindful.scheduling.internal.enums.AppointmentStatus.CONFIRMED).build());
            changeStatus(confirmed, doctor, terminal).andExpect(status().isOk());
        }
    }

    @Test
    void mysqlDeadlockUsesGenericRetryResponseAndLeavesSlotUnchanged() throws Exception {
        User doctor = user(Role.DOCTOR);
        User patient = user(Role.USER);
        Hospital hospital = hospitals.save(Hospital.builder().name(UUID.randomUUID().toString()).address("Synthetic").build());
        affiliations.save(DoctorHospital.builder().doctorId(doctor.getId()).hospital(hospital).build());
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        AvailabilitySlot slot = slots.save(AvailabilitySlot.builder().doctorId(doctor.getId()).hospital(hospital)
                .startTime(start).endTime(start.plusHours(1)).build());
        String body = json.writeValueAsString(Map.of("doctorId", doctor.getId(), "hospitalId", hospital.getId(),
                "availabilitySlotId", slot.getId()));
        var isolation = new org.springframework.transaction.support.DefaultTransactionDefinition();
        isolation.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_READ_COMMITTED);
        var transaction = transactionManager.getTransaction(isolation);
        var worker = Executors.newSingleThreadExecutor();
        var doctorLocked = new CountDownLatch(1);
        java.util.concurrent.Future<Boolean> competitor;
        try {
            new org.springframework.jdbc.core.JdbcTemplate(dataSource).queryForObject(
                    "select id from availability_slots where id = ? for update", Long.class, slot.getId());
            competitor = worker.submit(() -> {
                try (var connection = dataSource.getConnection()) {
                    connection.setAutoCommit(false);
                    try (var update = connection.prepareStatement("update users set updated_at = NOW(6) where id = ?")) {
                        update.setLong(1, doctor.getId());
                        update.executeUpdate();
                        // Give this transaction a higher rollback cost than the booking transaction.
                        update.setLong(1, patient.getId());
                        update.executeUpdate();
                        doctorLocked.countDown();
                        try (var lock = connection.prepareStatement("select id from availability_slots where id = ? for update")) {
                            lock.setLong(1, slot.getId());
                            lock.executeQuery().close();
                        }
                    } finally {
                        connection.rollback();
                    }
                    return true;
                }
            });
            assertTrue(doctorLocked.await(5, TimeUnit.SECONDS));
            mvc.perform(auth(post("/api/appointments").contentType("application/json").content(body), patient))
                    .andExpect(status().isServiceUnavailable()).andExpect(header().string("Retry-After", "1"))
                    .andExpect(content().string(""));
        } finally {
            transactionManager.rollback(transaction);
            worker.shutdown();
        }
        assertTrue(competitor.get(5, TimeUnit.SECONDS));
        assertTrue(appointments.findByDoctorId(doctor.getId()).isEmpty());
        assertTrue(slots.findById(slot.getId()).orElseThrow().getIsAvailable());
    }

    @Test
    void servletRejectsOversizedMultipartBeforeWriting() throws Exception {
        User caller = user(Role.USER);
        long before = posts.count();
        byte[] body = ("--test-boundary\r\nContent-Disposition: form-data; name=\"image\"; filename=\"image.png\""
                + "\r\nContent-Type: image/png\r\n\r\n" + "a".repeat(270000)
                + "\r\n--test-boundary--\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var request = java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://127.0.0.1:" + port + "/api/posts"))
                .header("Authorization", "Bearer " + jwt.generateToken(caller))
                .header("Content-Type", "multipart/form-data; boundary=test-boundary")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofByteArray(body)).build();
        var response = java.net.http.HttpClient.newHttpClient().send(request,
                java.net.http.HttpResponse.BodyHandlers.discarding());
        assertEquals(413, response.statusCode());
        assertEquals(before, posts.count());
    }

    @Test
    void servletPreservesPrivateImageErrorStatuses() throws Exception {
        User owner = user(Role.USER);
        User outsider = user(Role.USER);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdById(owner.getId()).build());
        String name = UUID.randomUUID() + ".png";
        String url = "/uploads/community/" + name;
        Post imagePost = posts.save(Post.builder().community(community).authorId(owner.getId())
                .title("Synthetic image").body("Synthetic").imageUrl(url).build());
        Path image = storage.resolve("community").resolve(name);
        Path original = storage.resolve("community").resolve(name + ".original");
        byte[] bytes = png(3);
        Files.write(image, bytes);
        try {
            var client = HttpClient.newHttpClient();
            assertEquals(401, readOverHttp(client, url, null).statusCode());
            assertEquals(401, readOverHttp(client, url, "invalid").statusCode());
            assertEquals(403, readOverHttp(client, url, jwt.generateToken(outsider)).statusCode());
            String ownerToken = jwt.generateToken(owner);
            var allowed = readOverHttp(client, url, ownerToken);
            assertEquals(200, allowed.statusCode());
            var decoded = ImageIO.read(new ByteArrayInputStream(allowed.body()));
            assertEquals(3, decoded.getWidth());
            assertEquals(3, decoded.getHeight());
            assertEquals(0xff000000, decoded.getRGB(0, 0));

            Files.move(image, original);
            Files.createSymbolicLink(image, original);
            assertEquals(404, readOverHttp(client, url, ownerToken).statusCode());
            assertEquals(401, readOverHttp(client, "/error", null).statusCode());
        } finally {
            Files.deleteIfExists(image);
            Files.deleteIfExists(original);
            posts.delete(imagePost);
        }
    }

    private HttpResponse<byte[]> readOverHttp(HttpClient client, String path, String token)
            throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    @Test
    void validatedImagesRequireCommunityAccessAndReplacementRemovesOldFile() throws Exception {
        User creator = user(Role.USER);
        User outsider = user(Role.USER);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdById(creator.getId()).build());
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
            mvc.perform(auth(post("/api/communities/{id}/join", community.getId()), outsider)).andExpect(status().isOk());
            mvc.perform(auth(get(url), outsider)).andExpect(status().isOk());
            mvc.perform(auth(delete("/api/communities/{id}/members/{member}", community.getId(), outsider.getId()),
                    creator)).andExpect(status().isOk());
            mvc.perform(auth(get(url), outsider)).andExpect(status().isForbidden());

            Post shared = posts.save(Post.builder().community(community).authorId(creator.getId()).title("Shared")
                    .body("Synthetic historical reference").imageUrl(url).build());
            mvc.perform(auth(multipart(org.springframework.http.HttpMethod.PUT, "/api/posts/{id}", shared.getId())
                    .file(dto).file(image), creator)).andExpect(status().isOk());
            assertTrue(Files.exists(original));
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
