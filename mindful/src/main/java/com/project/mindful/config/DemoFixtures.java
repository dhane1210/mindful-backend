package com.project.mindful.config;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.dtos.CreateAppointmentRequest;
import com.project.mindful.dtos.CreateAvailabilityRequest;
import com.project.mindful.enums.CommunityRole;
import com.project.mindful.enums.ReactionType;
import com.project.mindful.enums.Role;
import com.project.mindful.enums.UserStatus;
import com.project.mindful.models.*;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.AppointmentService;
import com.project.mindful.services.ChatService;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "mindful.demo.enabled", havingValue = "true")
final class DemoFixtures {
    private static final String CLINIC = "Mindful Demo - Silver Fern Clinic";
    private static final String LICENSE = "FICTIONAL-MINDFUL-001";
    private static final Identity ROWAN = new Identity("rowan", "Demo Rowan Vale", Role.USER);
    private static final Identity MIRA = new Identity("mira", "Demo Mira Reed", Role.USER);
    private static final Identity DOCTOR = new Identity("doctor", "Demo Dr. Avery Finch", Role.DOCTOR);

    private final EntityManager entities;
    private final UserRepository users;
    private final AppointmentService appointments;
    private final ChatService chat;
    private final PasswordEncoder encoder;
    private final String userPassword;
    private final String doctorPassword;

    DemoFixtures(EntityManager entities, UserRepository users, AppointmentService appointments, ChatService chat,
                 PasswordEncoder encoder, @Value("${MINDFUL_DEMO_USER_PASSWORD:}") String userPassword,
                 @Value("${MINDFUL_DEMO_DOCTOR_PASSWORD:}") String doctorPassword) {
        this.entities = entities;
        this.users = users;
        this.appointments = appointments;
        this.chat = chat;
        this.encoder = encoder;
        this.userPassword = userPassword;
        this.doctorPassword = doctorPassword;
    }

    void insertIfAbsent() {
        var rowan = users.findByEmail(ROWAN.email()).orElse(null);
        var mira = users.findByEmail(MIRA.email()).orElse(null);
        var doctor = users.findByEmail(DOCTOR.email()).orElse(null);
        var clinics = entities.createQuery("from Hospital where name = :name", Hospital.class)
                .setParameter("name", CLINIC).getResultList();
        if (ROWAN.matches(rowan) && MIRA.matches(mira) && DOCTOR.matches(doctor) && clinics.size() == 1) {
            DoctorProfile profile = entities.find(DoctorProfile.class, doctor.getId());
            if (profile != null && LICENSE.equals(profile.getLicenseNo())) {
                return;
            }
        }

        if (rowan != null || mira != null || doctor != null || !clinics.isEmpty()
                || List.of(ROWAN, MIRA, DOCTOR).stream().anyMatch(identity -> users.existsByUsername(identity.name()))) {
            throw new IllegalStateException("Demo fixture identities conflict. Verify and reset the disposable demo database.");
        }

        validatePassword(userPassword);
        validatePassword(doctorPassword);
        rowan = createUser(ROWAN, userPassword);
        mira = createUser(MIRA, userPassword);
        doctor = createUser(DOCTOR, doctorPassword);
        entities.persist(DoctorProfile.builder().user(doctor).licenseNo(LICENSE).specialty("Counseling psychology").build());

        Hospital clinic = Hospital.builder().name(CLINIC).address("18 Paper Birch Lane, fictional Bellmere")
                .contactNumber("+1-202-555-0142").website("https://silver-fern.example").build();
        entities.persist(clinic);

        Community community = Community.builder().name("Demo Evening Reset Circle").topicTag("Daily routines")
                .description("A fictional group sharing small ways to unwind after busy days.").createdBy(rowan).build();
        entities.persist(community);
        for (User member : List.of(rowan, mira, doctor)) {
            entities.persist(CommunityMember.builder().id(new CommunityMemberKey()).community(community).user(member)
                    .role(member == rowan ? CommunityRole.OWNER : CommunityRole.MEMBER).build());
        }
        insertDiscussion(community, rowan, mira);
        schedule(clinic, doctor, rowan);
        insertAssessment(rowan, 4);
        insertAssessment(mira, 6);

        String room = "community-" + community.getId();
        chat.saveMessage(ChatMessageDto.builder().roomId(room).message("I tried a ten-minute walk after work.").build(), rowan);
        chat.saveMessage(ChatMessageDto.builder().roomId(room).message("I'll try that before dinner tomorrow.").build(), mira);

        Instant start = Instant.now().plus(3, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Meeting meeting = Meeting.builder().community(community).host(rowan).title("Evening routine check-in")
                .description("Share one small habit that helped this week.").startTime(start)
                .endTime(start.plus(30, ChronoUnit.MINUTES)).meetingId(UUID.randomUUID().toString()).build();
        entities.persist(meeting);
        entities.persist(MeetingAttendee.builder().meeting(meeting).user(mira).build());
    }

    private void insertDiscussion(Community community, User rowan, User mira) {
        Post post = Post.builder().community(community).author(rowan).title("Making space after work")
                .body("What is one small thing you do to mark the end of a busy day?").build();
        entities.persist(post);
        entities.persist(Blog.builder().community(community).author(mira).title("A quieter evening routine")
                .content("I put my notebook beside the kettle and write down one good moment while the water boils.").build());
        Comment comment = Comment.builder().post(post).author(mira).body("I close my laptop and make tea.").build();
        entities.persist(comment);
        entities.persist(Comment.builder().post(post).parentComment(comment).author(rowan)
                .body("I like having a clear stopping point.").build());
        entities.persist(Reaction.builder().post(post).user(mira).type(ReactionType.SUPPORT).build());
        entities.persist(Reaction.builder().comment(comment).user(rowan).type(ReactionType.THANKFUL).build());
    }

    private void schedule(Hospital clinic, User doctor, User patient) {
        appointments.addHospitalToDoctor(doctor, clinic.getId());
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).truncatedTo(ChronoUnit.HOURS);
        long bookedSlot = appointments.createAvailabilitySlot(doctor, slot(clinic, start)).getId();
        appointments.createAvailabilitySlot(doctor, slot(clinic, start.plusHours(1)));
        var request = new CreateAppointmentRequest();
        request.setDoctorId(doctor.getId());
        request.setHospitalId(clinic.getId());
        request.setAvailabilitySlotId(bookedSlot);
        request.setReason("Discuss a manageable evening routine.");
        appointments.createAppointment(request, patient.getId());
    }

    private CreateAvailabilityRequest slot(Hospital clinic, LocalDateTime start) {
        var request = new CreateAvailabilityRequest();
        request.setHospitalId(clinic.getId());
        request.setStartTime(start);
        request.setEndTime(start.plusMinutes(30));
        return request;
    }

    private void insertAssessment(User user, int score) {
        var result = new QuizResult();
        result.setUser(user);
        result.setScore(score);
        result.setSubmittedAt(Instant.now());
        entities.persist(result);
    }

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
