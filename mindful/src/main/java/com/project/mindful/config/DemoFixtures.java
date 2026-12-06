package com.project.mindful.config;

import com.project.mindful.accounts.DemoAccounts;
import com.project.mindful.scheduling.DemoScheduling;
import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.enums.CommunityRole;
import com.project.mindful.enums.ReactionType;
import com.project.mindful.models.*;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.services.ChatService;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "mindful.demo.enabled", havingValue = "true")
final class DemoFixtures {
    private final EntityManager entities;
    private final DemoAccounts accounts;
    private final DemoScheduling scheduling;
    private final ChatService chat;

    DemoFixtures(EntityManager entities, DemoAccounts accounts, DemoScheduling scheduling, ChatService chat) {
        this.entities = entities;
        this.accounts = accounts;
        this.scheduling = scheduling;
        this.chat = chat;
    }

    void insertIfAbsent() {
        var seeded = accounts.insertIfAbsent(scheduling.existingClinicCount());
        if (seeded.isEmpty()) {
            return;
        }
        var ids = seeded.orElseThrow();
        User rowan = entities.getReference(User.class, ids.rowan());
        User mira = entities.getReference(User.class, ids.mira());
        User doctor = entities.getReference(User.class, ids.doctor());

        Long clinicId = scheduling.seedClinic();

        Community community = Community.builder().name("Demo Evening Reset Circle").topicTag("Daily routines")
                .description("A fictional group sharing small ways to unwind after busy days.").createdBy(rowan).build();
        entities.persist(community);
        for (User member : List.of(rowan, mira, doctor)) {
            entities.persist(CommunityMember.builder().id(new CommunityMemberKey()).community(community).user(member)
                    .role(member == rowan ? CommunityRole.OWNER : CommunityRole.MEMBER).build());
        }
        insertDiscussion(community, rowan, mira);
        scheduling.seedAppointments(clinicId, ids.doctor(), ids.rowan());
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

    private void insertAssessment(User user, int score) {
        var result = new QuizResult();
        result.setUser(user);
        result.setScore(score);
        result.setSubmittedAt(Instant.now());
        entities.persist(result);
    }
}
