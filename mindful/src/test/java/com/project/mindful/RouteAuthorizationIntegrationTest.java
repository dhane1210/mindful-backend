package com.project.mindful;

import com.project.mindful.enums.BadgeTier;
import com.project.mindful.enums.Role;
import com.project.mindful.enums.UserStatus;
import com.project.mindful.models.*;
import com.project.mindful.repositories.*;
import com.project.mindful.services.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class RouteAuthorizationIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private TransactionTemplate transactions;
    @Autowired private UserRepository users;
    @Autowired private HospitalRepository hospitals;
    @Autowired private DoctorProfileRepository profiles;
    @Autowired private DoctorBadgeHistoryRepository badges;
    @Autowired private CommunityRepository communities;
    @Autowired private CommunityMemberRepository members;
    @Autowired private AvailabilitySlotRepository slots;
    @Autowired private MeetingRepository meetings;
    @Autowired private MeetingAttendeeRepository attendees;
    @Autowired private JwtService jwt;
    @Autowired private PasswordEncoder encoder;

    @Test
    void deniedHospitalBadgeAndRankWritesLeaveStoredStateIntact() throws Exception {
        User doctor = doctor(UserStatus.ACTIVE);
        User other = doctor(UserStatus.ACTIVE);
        User admin = user(Role.ADMIN, UserStatus.ACTIVE);
        Hospital hospital = hospital();
        String payload = """
                {"name":"Changed","address":"Changed"}
                """;
        long hospitalsBefore = hospitals.count();
        long historyBefore = badges.count();
        mvc.perform(get("/api/hospitals/{id}", hospital.getId())).andExpect(status().isOk());
        mvc.perform(post("/api/hospitals").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/hospitals/{id}", hospital.getId()).header("Authorization", bearer(doctor))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/hospitals/{id}", hospital.getId()).header("Authorization", bearer(doctor)))
                .andExpect(status().isForbidden());
        assertEquals(hospitalsBefore, hospitals.count());
        assertEquals(hospital.getName(), hospitals.findById(hospital.getId()).orElseThrow().getName());
        mvc.perform(post("/api/doctors/{id}/badge", doctor.getId()).param("tier", "MASTER")
                        .header("Authorization", bearer(doctor))).andExpect(status().isForbidden());
        mvc.perform(post("/api/doctors/{id}/recalculate-rank", doctor.getId())
                        .header("Authorization", bearer(other))).andExpect(status().isForbidden());
        DoctorProfile unchanged = profiles.findById(doctor.getId()).orElseThrow();
        assertEquals(BadgeTier.NOVICE, unchanged.getBadgeTier());
        assertEquals(0, unchanged.getXpPoints());
        assertEquals(historyBefore, badges.count());

        mvc.perform(post("/api/doctors/{id}/badge", doctor.getId()).param("tier", "MASTER")
                        .header("Authorization", bearer(admin))).andExpect(status().isOk());
        assertEquals(historyBefore + 1, badges.count());
        mvc.perform(post("/api/doctors/{id}/recalculate-rank", doctor.getId())
                        .header("Authorization", bearer(doctor))).andExpect(status().isOk());
        assertEquals(300, profiles.findById(doctor.getId()).orElseThrow().getXpPoints());
        mvc.perform(put("/api/hospitals/{id}", hospital.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(payload)).andExpect(status().isOk());
    }

    @Test
    void discoveryOnlyIncludesActiveDoctorsAndUsesDisplayUsername() throws Exception {
        User active = doctor(UserStatus.ACTIVE);
        Hospital hospital = hospital();
        slot(active, hospital);
        for (UserStatus state : new UserStatus[]{UserStatus.PENDING, UserStatus.REJECTED, UserStatus.SUSPENDED}) {
            User inactive = doctor(state);
            slot(inactive, hospital);
            mvc.perform(get("/api/doctors/{id}", inactive.getId())).andExpect(status().isNotFound());
            mvc.perform(get("/api/doctors/profile/{id}", inactive.getId())).andExpect(status().isNotFound());
            for (String route : new String[]{"/api/doctors/leaderboard?limit=100", "/api/doctors/available"}) {
                mvc.perform(get(route)).andExpect(content().string(
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(inactive.getDisplayUsername()))));
            }
        }
        mvc.perform(get("/api/doctors/{id}", active.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.username").value(active.getDisplayUsername()))
                .andExpect(jsonPath("$.user.email").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.user.mentalState").doesNotHaveJsonPath());
        for (String route : new String[]{"/api/doctors/leaderboard?limit=100", "/api/doctors/available"}) {
            mvc.perform(get(route)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString(active.getDisplayUsername())));
        }
    }

    @Test
    void privateProfilesStatisticsAndCommunityRostersEnforceOwnership() throws Exception {
        User owner = doctor(UserStatus.ACTIVE);
        User outsider = user(Role.USER, UserStatus.ACTIVE);
        User member = user(Role.USER, UserStatus.ACTIVE);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdBy(owner).build());
        mvc.perform(post("/api/communities/{id}/join/{userId}", community.getId(), member.getId())
                        .header("Authorization", bearer(outsider))).andExpect(status().isForbidden());
        assertFalse(members.existsByCommunityIdAndUserId(community.getId(), member.getId()));
        mvc.perform(post("/api/communities/{id}/join", community.getId())
                        .header("Authorization", bearer(member))).andExpect(status().isOk());
        mvc.perform(get("/api/communities/{id}/members", community.getId())
                        .header("Authorization", bearer(outsider))).andExpect(status().isForbidden());
        mvc.perform(get("/api/communities/{id}/members", community.getId()).header("Authorization", bearer(member)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].username").value(member.getDisplayUsername()))
                .andExpect(jsonPath("$[0].mentalState").doesNotHaveJsonPath())
                .andExpect(jsonPath("$[0].email").doesNotHaveJsonPath());
        for (String route : new String[]{"/api/users/{id}", "/api/users/{id}/mental-state"}) {
            mvc.perform(get(route, member.getId()).header("Authorization", bearer(owner)))
                    .andExpect(status().isForbidden());
            mvc.perform(get(route, member.getId()).header("Authorization", bearer(member)))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/api/doctors/{id}/stats", owner.getId()).header("Authorization", bearer(outsider)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/doctors/{id}/patients", owner.getId()).header("Authorization", bearer(outsider)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/doctors/{id}/patients", owner.getId()).header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].username").value(member.getDisplayUsername()))
                .andExpect(jsonPath("$[0].mentalState").doesNotHaveJsonPath());
        mvc.perform(get("/api/doctors/{id}/stats", owner.getId()).header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalMembers").value(1))
                .andExpect(jsonPath("$.predictionDistribution").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.totalAnalyses").doesNotHaveJsonPath());
    }

    @Test
    void meetingRosterRequiresHostOrCurrentParticipant() throws Exception {
        User host = user(Role.USER, UserStatus.ACTIVE);
        User participant = user(Role.USER, UserStatus.ACTIVE);
        User outsider = user(Role.USER, UserStatus.ACTIVE);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdBy(host).build());
        Meeting meeting = meetings.save(Meeting.builder().community(community).host(host).title("Meeting")
                .description("Synthetic meeting").startTime(Instant.now()).endTime(Instant.now().plusSeconds(300))
                .meetingId(UUID.randomUUID().toString()).build());
        MeetingAttendee attendance = attendees.save(MeetingAttendee.builder().meeting(meeting).user(participant).build());
        String path = "/api/meetings/{id}/attendees";
        mvc.perform(get(path, meeting.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get(path, meeting.getId()).header("Authorization", bearer(outsider)))
                .andExpect(status().isForbidden());
        for (User caller : new User[]{host, participant}) {
            mvc.perform(get(path, meeting.getId()).header("Authorization", bearer(caller)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].username").value(participant.getDisplayUsername()))
                    .andExpect(jsonPath("$[0].email").doesNotHaveJsonPath())
                    .andExpect(jsonPath("$[0].mentalState").doesNotHaveJsonPath());
        }
        attendance.setLeftAt(Instant.now());
        attendees.save(attendance);
        mvc.perform(get(path, meeting.getId()).header("Authorization", bearer(participant)))
                .andExpect(status().isForbidden());
    }

    private User doctor(UserStatus status) {
        return transactions.execute(transaction -> {
            User doctor = user(Role.DOCTOR, status);
            profiles.save(DoctorProfile.builder().user(doctor).licenseNo(UUID.randomUUID().toString())
                    .specialty("General").totalPoints(300).build());
            return doctor;
        });
    }

    private User user(Role role, UserStatus status) {
        String name = UUID.randomUUID().toString();
        return users.save(User.builder().username(name).email(name + "@example.test")
                .passwordHash(encoder.encode(UUID.randomUUID().toString())).role(role).status(status).build());
    }

    private Hospital hospital() {
        return hospitals.save(Hospital.builder().name(UUID.randomUUID().toString()).address("Synthetic address").build());
    }

    private void slot(User doctor, Hospital hospital) {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        slots.save(AvailabilitySlot.builder().doctor(doctor).hospital(hospital).startTime(start)
                .endTime(start.plusHours(1)).build());
    }

    private String bearer(User user) {
        return "Bearer " + jwt.generateToken(user);
    }
}
