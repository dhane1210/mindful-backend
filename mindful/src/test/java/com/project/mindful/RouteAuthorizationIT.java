package com.project.mindful;

import com.project.mindful.community.internal.meetings.MeetingAttendeeRepository;

import com.project.mindful.community.internal.meetings.MeetingRepository;

import com.project.mindful.community.internal.meetings.MeetingAttendee;

import com.project.mindful.community.internal.meetings.Meeting;

import com.project.mindful.community.internal.discussion.ReactionRepository;

import com.project.mindful.community.internal.discussion.CommentRepository;

import com.project.mindful.community.internal.discussion.BlogRepository;

import com.project.mindful.community.internal.discussion.PostRepository;

import com.project.mindful.community.internal.discussion.Blog;

import com.project.mindful.community.internal.discussion.Post;

import com.project.mindful.community.internal.membership.CommunityMemberRepository;

import com.project.mindful.community.internal.membership.CommunityRepository;

import com.project.mindful.community.internal.membership.Community;

import com.project.mindful.assessments.internal.repositories.QuizResultRepository;
import com.project.mindful.accounts.internal.enums.BadgeTier;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.scheduling.internal.models.AvailabilitySlot;
import com.project.mindful.scheduling.internal.models.Hospital;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.models.DoctorProfile;
import com.project.mindful.scheduling.internal.repositories.AvailabilitySlotRepository;
import com.project.mindful.scheduling.internal.repositories.HospitalRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.accounts.internal.repositories.DoctorProfileRepository;
import com.project.mindful.accounts.internal.repositories.DoctorBadgeHistoryRepository;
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
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("integration-test")
@Import(MySqlTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class RouteAuthorizationIT {
    @Autowired private MockMvc mvc;
    @Autowired private QuizResultRepository quizResults;
    @Autowired private TransactionTemplate transactions;
    @Autowired private UserRepository users;
    @Autowired private PostRepository posts;
    @Autowired private BlogRepository blogs;
    @Autowired private CommentRepository comments;
    @Autowired private ReactionRepository reactions;
    @Autowired private com.fasterxml.jackson.databind.ObjectMapper json;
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
    void quizSubmissionRequiresAuthenticationAndStoresOnlyTheCallersResult() throws Exception {
        User caller = user(Role.USER, UserStatus.ACTIVE);
        User other = user(Role.USER, UserStatus.ACTIVE);
        String endpoint = "/api/quiz/submit";
        String payload = """
                {"userId":%d,"score":6,"result":"ignored","submittedAt":"2000-01-01T00:00:00Z"}
                """;

        mvc.perform(post(endpoint).contentType(MediaType.APPLICATION_JSON).content(payload.formatted(caller.getId())))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(endpoint).header("Authorization", bearer(caller)).contentType(MediaType.APPLICATION_JSON)
                        .content(payload.formatted(other.getId())))
                .andExpect(status().isForbidden());
        mvc.perform(post(endpoint).header("Authorization", bearer(caller)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":6}"))
                .andExpect(status().isForbidden());
        assertEquals(0, quizResults.count());

        Instant beforeSubmission = Instant.now();
        mvc.perform(post(endpoint).header("Authorization", bearer(caller)).contentType(MediaType.APPLICATION_JSON)
                        .content(payload.formatted(caller.getId())))
                .andExpect(status().isOk()).andExpect(content().string("Quiz submitted"));

        var stored = quizResults.findAll();
        assertEquals(1, stored.size());
        var result = stored.get(0);
        assertEquals(caller.getId(), result.getUserId());
        assertEquals(6, result.getScore());
        assertFalse(result.getSubmittedAt().isBefore(beforeSubmission.minusMillis(1)));
        assertEquals(caller.getMentalState(), users.findById(caller.getId()).orElseThrow().getMentalState());
    }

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
    void doctorDirectoryAndProfileExposeOnlySuppliedProfessionalDetails() throws Exception {
        String name = UUID.randomUUID().toString();
        String email = name + "@example.test";
        String payload = json.writeValueAsString(java.util.Map.of(
                "username", name, "email", email, "password", UUID.randomUUID().toString(), "role", "DOCTOR"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk());
        User registered = users.findByEmail(email).orElseThrow();
        var stored = profiles.findById(registered.getId()).orElseThrow();
        assertNull(stored.getLicenseNo());
        assertNull(stored.getSpecialty());

        User admin = user(Role.ADMIN, UserStatus.ACTIVE);
        mvc.perform(post("/api/admin/approve-doctor/{id}", registered.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        Hospital clinic = hospital();
        slot(registered, clinic);
        mvc.perform(get("/api/doctors/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].user.username", registered.getId())
                        .value(org.hamcrest.Matchers.contains(name)));
        mvc.perform(get("/api/doctors/profile/{id}", registered.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.licenseNo").doesNotExist())
                .andExpect(jsonPath("$.specialty").doesNotExist());

        User legacy = doctor(UserStatus.ACTIVE);
        var oldProfile = profiles.findById(legacy.getId()).orElseThrow();
        oldProfile.setLicenseNo("TBD");
        profiles.save(oldProfile);
        mvc.perform(get("/api/doctors/profile/{id}", legacy.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.licenseNo").doesNotExist()).andExpect(jsonPath("$.specialty").doesNotExist());
        assertEquals("TBD", profiles.findById(legacy.getId()).orElseThrow().getLicenseNo());

        User qualified = doctor(UserStatus.ACTIVE);
        mvc.perform(get("/api/doctors/profile/{id}", qualified.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.specialty").value("General"))
                .andExpect(jsonPath("$.licenseNo").value(profiles.findById(qualified.getId()).orElseThrow().getLicenseNo()));
    }

    @Test
    void discoveryOnlyIncludesActiveDoctorsAndUsesDisplayUsername() throws Exception {
        User active = doctor(UserStatus.ACTIVE);
        Hospital hospital = hospital();
        slot(active, hospital);
        slot(active, hospital, LocalDateTime.now().plusDays(2), true);
        User pastOnly = doctor(UserStatus.ACTIVE);
        slot(pastOnly, hospital, LocalDateTime.now().minusDays(1), true);
        User unavailable = doctor(UserStatus.ACTIVE);
        slot(unavailable, hospital, LocalDateTime.now().plusDays(1), false);
        var available = mvc.perform(get("/api/doctors/available")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].id", active.getId()).value(org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$[?(@.id == %d)]", pastOnly.getId()).isEmpty())
                .andExpect(jsonPath("$[?(@.id == %d)]", unavailable.getId()).isEmpty())
                .andReturn().getResponse().getContentAsString();
        var profile = mvc.perform(get("/api/doctors/profile/{id}", active.getId())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var listedProfile = java.util.stream.StreamSupport.stream(json.readTree(available).spliterator(), false)
                .filter(item -> item.path("id").asLong() == active.getId())
                .findFirst().orElseThrow();
        assertEquals(json.readTree(profile), listedProfile);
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
                .createdById(owner.getId()).build());
        mvc.perform(post("/api/communities/{id}/join/{userId}", community.getId(), member.getId())
                        .header("Authorization", bearer(outsider))).andExpect(status().isForbidden());
        assertFalse(members.existsById_CommunityIdAndId_UserId(community.getId(), member.getId()));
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
    void onlyCommunityCreatorOrMemberCanScheduleMeetings() throws Exception {
        User creator = user(Role.USER, UserStatus.ACTIVE);
        User member = user(Role.USER, UserStatus.ACTIVE);
        User outsider = user(Role.USER, UserStatus.ACTIVE);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdById(creator.getId()).build());
        mvc.perform(post("/api/communities/{id}/join", community.getId())
                .header("Authorization", bearer(member))).andExpect(status().isOk());
        String payload = """
                {"communityId":%d,"hostId":%d,"title":"Synthetic meeting","description":"Fixture",
                 "startTime":"2030-01-01T10:00:00Z","endTime":"2030-01-01T11:00:00Z"}
                """.formatted(community.getId(), creator.getId());
        long before = meetings.count();

        mvc.perform(post("/api/meetings").header("Authorization", bearer(outsider))
                .contentType(MediaType.APPLICATION_JSON).content(payload)).andExpect(status().isForbidden());
        assertEquals(before, meetings.count());
        for (User host : new User[]{creator, member}) {
            mvc.perform(post("/api/meetings").header("Authorization", bearer(host))
                    .contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.communityId").value(community.getId()))
                    .andExpect(jsonPath("$.hostId").value(host.getId()))
                    .andExpect(jsonPath("$.meetingId").isString());
        }
        assertEquals(before + 2, meetings.count());
    }

    @Test
    void meetingRosterRequiresHostOrCurrentParticipant() throws Exception {
        User host = user(Role.USER, UserStatus.ACTIVE);
        User participant = user(Role.USER, UserStatus.ACTIVE);
        User outsider = user(Role.USER, UserStatus.ACTIVE);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdById(host.getId()).build());
        Meeting meeting = meetings.save(Meeting.builder().community(community).hostId(host.getId()).title("Meeting")
                .description("Synthetic meeting").startTime(Instant.now()).endTime(Instant.now().plusSeconds(300))
                .meetingId(UUID.randomUUID().toString()).build());
        MeetingAttendee attendance = attendees.save(MeetingAttendee.builder().meeting(meeting).userId(participant.getId()).build());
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

    @Test
    void discussionWritesRequireMembershipAndOwnershipAndPublicStatsStayAggregate() throws Exception {
        User owner = user(Role.USER, UserStatus.ACTIVE);
        User author = user(Role.USER, UserStatus.ACTIVE);
        User outsider = user(Role.USER, UserStatus.ACTIVE);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdById(owner.getId()).build());
        mvc.perform(post("/api/communities/{id}/join", community.getId())
                .header("Authorization", bearer(author))).andExpect(status().isOk());
        Post target = posts.save(Post.builder().community(community).authorId(owner.getId()).title("Synthetic")
                .body("Synthetic").anonymous(true).build());
        mvc.perform(get("/api/posts/{id}", target.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.authorId").doesNotExist());
        String comment = json.writeValueAsString(java.util.Map.of("postId", target.getId(),
                "authorId", owner.getId(), "body", "Synthetic comment"));
        long commentCount = comments.count();
        mvc.perform(post("/api/comments").contentType(MediaType.APPLICATION_JSON).content(comment))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/comments").header("Authorization", bearer(outsider))
                .contentType(MediaType.APPLICATION_JSON).content(comment)).andExpect(status().isForbidden());
        assertEquals(commentCount, comments.count());
        long commentId = json.readTree(mvc.perform(post("/api/comments").header("Authorization", bearer(author))
                .contentType(MediaType.APPLICATION_JSON).content(comment)).andExpect(status().isOk())
                .andExpect(jsonPath("$.authorId").value(author.getId()))
                .andExpect(jsonPath("$.authorName").value(author.getDisplayUsername()))
                .andReturn().getResponse().getContentAsString()).path("id").asLong();
        mvc.perform(delete("/api/comments/{id}", commentId).header("Authorization", bearer(owner)))
                .andExpect(status().isForbidden());
        assertFalse(comments.findById(commentId).orElseThrow().getIsDeleted());
        mvc.perform(get("/api/comments/{id}", commentId).header("Authorization", bearer(outsider)))
                .andExpect(status().isForbidden());

        String reaction = json.writeValueAsString(java.util.Map.of("postId", target.getId(),
                "userId", owner.getId(), "type", "LIKE"));
        long reactionCount = reactions.count();
        mvc.perform(post("/api/reactions").header("Authorization", bearer(outsider))
                .contentType(MediaType.APPLICATION_JSON).content(reaction)).andExpect(status().isForbidden());
        assertEquals(reactionCount, reactions.count());
        long reactionId = json.readTree(mvc.perform(post("/api/reactions").header("Authorization", bearer(author))
                .contentType(MediaType.APPLICATION_JSON).content(reaction)).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(author.getId()))
                .andExpect(jsonPath("$.userName").value(author.getDisplayUsername()))
                .andReturn().getResponse().getContentAsString()).path("id").asLong();
        mvc.perform(delete("/api/reactions/{id}", reactionId).header("Authorization", bearer(owner)))
                .andExpect(status().isForbidden());
        assertTrue(reactions.existsById(reactionId));
        String stats = "/api/reactions/post/" + target.getId() + "/stats";
        mvc.perform(get(stats).param("userId", author.getId().toString())).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReactions").value(1)).andExpect(jsonPath("$.userReaction").doesNotExist());
        mvc.perform(get(stats).header("Authorization", bearer(owner)).param("userId", author.getId().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userReaction").doesNotExist());
        mvc.perform(get(stats).header("Authorization", bearer(author)).param("userId", owner.getId().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userReaction").value("LIKE"));
        mvc.perform(delete("/api/communities/{id}/members/{member}", community.getId(), author.getId())
                .header("Authorization", bearer(owner))).andExpect(status().isOk());
        mvc.perform(get("/api/reactions/post/{id}", target.getId()).header("Authorization", bearer(author)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/comments/{id}", commentId).header("Authorization", bearer(author)))
                .andExpect(status().isForbidden());
    }

    @Test
    void communityBlogPublishingRequiresMembershipOrCreatorAccess() throws Exception {
        User creator = user(Role.USER, UserStatus.ACTIVE);
        User member = user(Role.USER, UserStatus.ACTIVE);
        User outsider = user(Role.USER, UserStatus.ACTIVE);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdById(creator.getId()).build());
        mvc.perform(post("/api/communities/{id}/join", community.getId())
                        .header("Authorization", bearer(member))).andExpect(status().isOk());
        long count = blogs.count();
        String payload = json.writeValueAsString(java.util.Map.of(
                "communityId", community.getId(), "authorId", creator.getId(),
                "title", "Synthetic article", "content", "Synthetic content"));

        mvc.perform(post("/api/blogs").header("Authorization", bearer(outsider))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isForbidden());
        assertEquals(count, blogs.count());
        assertFalse(members.existsById_CommunityIdAndId_UserId(community.getId(), creator.getId()));
        for (User allowed : java.util.List.of(creator, member)) {
            mvc.perform(post("/api/blogs").header("Authorization", bearer(allowed))
                            .contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.authorId").value(allowed.getId()));
        }
        assertEquals(count + 2, blogs.count());
    }

    @Test
    void publicMeetingDiscoveryOmitsTransportAndParticipantInformationAndBlogDeletionIsOwnerOnly() throws Exception {
        User host = user(Role.USER, UserStatus.ACTIVE);
        User outsider = user(Role.USER, UserStatus.ACTIVE);
        Community community = communities.save(Community.builder().name(UUID.randomUUID().toString())
                .createdById(host.getId()).build());
        Meeting meeting = meetings.save(Meeting.builder().community(community).hostId(host.getId())
                .title("https://example.test/private-link").description("synthetic meeting credential")
                .startTime(Instant.now()).endTime(Instant.now().plusSeconds(300))
                .meetingId(UUID.randomUUID().toString()).build());
        attendees.save(MeetingAttendee.builder().meeting(meeting).userId(host.getId()).build());
        mvc.perform(get("/api/meetings/community/{id}", community.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(meeting.getId()))
                .andExpect(jsonPath("$[0].meetingId").doesNotExist())
                .andExpect(jsonPath("$[0].title").doesNotExist())
                .andExpect(jsonPath("$[0].description").doesNotExist())
                .andExpect(jsonPath("$[0].hostId").doesNotExist())
                .andExpect(jsonPath("$[0].attendeeCount").doesNotExist());
        mvc.perform(get("/api/meetings/{key}", meeting.getMeetingId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/meetings/{key}", meeting.getMeetingId()).header("Authorization", bearer(outsider)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/meetings/{id}/join", meeting.getId()).header("Authorization", bearer(outsider)))
                .andExpect(status().isForbidden());
        assertTrue(attendees.findByMeetingIdAndUserId(meeting.getId(), outsider.getId()).isEmpty());
        mvc.perform(get("/api/meetings/community/{id}", community.getId()).header("Authorization", bearer(host)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].meetingId").value(meeting.getMeetingId()));

        Blog blog = blogs.save(Blog.builder().authorId(host.getId()).title("Synthetic").content("Synthetic").build());
        mvc.perform(delete("/api/blogs/{id}", blog.getId()).header("Authorization", bearer(outsider)))
                .andExpect(status().isForbidden());
        assertTrue(blogs.existsById(blog.getId()));
        mvc.perform(delete("/api/blogs/{id}", blog.getId()).header("Authorization", bearer(host)))
                .andExpect(status().isNoContent());
        assertFalse(blogs.existsById(blog.getId()));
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
        slot(doctor, hospital, LocalDateTime.now().plusDays(1), true);
    }

    private void slot(User doctor, Hospital hospital, LocalDateTime start, boolean available) {
        slots.save(AvailabilitySlot.builder().doctorId(doctor.getId()).hospital(hospital).startTime(start)
                .endTime(start.plusHours(1)).isAvailable(available).build());
    }

    private String bearer(User user) {
        return "Bearer " + jwt.generateToken(user);
    }
}
