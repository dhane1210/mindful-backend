package com.project.mindful.community;

import com.project.mindful.accounts.AccountLookup;
import lombok.RequiredArgsConstructor;
import com.project.mindful.community.internal.meetings.MeetingAttendee;
import com.project.mindful.community.internal.meetings.Meeting;
import com.project.mindful.community.internal.discussion.Reaction;
import com.project.mindful.community.internal.discussion.Comment;
import com.project.mindful.community.internal.discussion.Blog;
import com.project.mindful.community.internal.discussion.Post;
import com.project.mindful.community.internal.membership.CommunityMemberKey;
import com.project.mindful.community.internal.membership.CommunityMember;
import com.project.mindful.community.internal.membership.Community;
import com.project.mindful.community.internal.chat.ChatMessageDto;
import com.project.mindful.community.internal.membership.CommunityRole;
import com.project.mindful.community.internal.discussion.ReactionType;
import com.project.mindful.community.internal.chat.ChatService;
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
@RequiredArgsConstructor
public class DemoCommunity {
    private final EntityManager entities;
    private final ChatService chat;
    private final AccountLookup accounts;

    public Long seedDiscussion(Long rowan, Long mira, Long doctor) {
        Community community = Community.builder().name("Demo Evening Reset Circle").topicTag("Daily routines")
                .description("A fictional group sharing small ways to unwind after busy days.").createdById(rowan).build();
        entities.persist(community);
        for (Long member : List.of(rowan, mira, doctor)) {
            entities.persist(CommunityMember.builder().id(new CommunityMemberKey(community.getId(), member)).community(community)
                    .role(member.equals(rowan) ? CommunityRole.OWNER : CommunityRole.MEMBER).build());
        }
        insertDiscussion(community, rowan, mira);
        return community.getId();
    }

    public void seedChatAndMeeting(Long communityId, Long rowan, Long mira) {
        Community community = entities.getReference(Community.class, communityId);
        String room = "community-" + community.getId();
        chat.saveMessage(ChatMessageDto.builder().roomId(room).message("I tried a ten-minute walk after work.").build(), accounts.findById(rowan).orElseThrow());
        chat.saveMessage(ChatMessageDto.builder().roomId(room).message("I'll try that before dinner tomorrow.").build(), accounts.findById(mira).orElseThrow());

        Instant start = Instant.now().plus(3, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Meeting meeting = Meeting.builder().community(community).hostId(rowan).title("Evening routine check-in")
                .description("Share one small habit that helped this week.").startTime(start)
                .endTime(start.plus(30, ChronoUnit.MINUTES)).meetingId(UUID.randomUUID().toString()).build();
        entities.persist(meeting);
        entities.persist(MeetingAttendee.builder().meeting(meeting).userId(mira).build());
    }

    private void insertDiscussion(Community community, Long rowan, Long mira) {
        Post post = Post.builder().community(community).authorId(rowan).title("Making space after work")
                .body("What is one small thing you do to mark the end of a busy day?").build();
        entities.persist(post);
        entities.persist(Blog.builder().community(community).authorId(mira).title("A quieter evening routine")
                .content("I put my notebook beside the kettle and write down one good moment while the water boils.").build());
        Comment comment = Comment.builder().post(post).authorId(mira).body("I close my laptop and make tea.").build();
        entities.persist(comment);
        entities.persist(Comment.builder().post(post).parentComment(comment).authorId(rowan)
                .body("I like having a clear stopping point.").build());
        entities.persist(Reaction.builder().post(post).userId(mira).type(ReactionType.SUPPORT).build());
        entities.persist(Reaction.builder().comment(comment).userId(rowan).type(ReactionType.THANKFUL).build());
    }
}
