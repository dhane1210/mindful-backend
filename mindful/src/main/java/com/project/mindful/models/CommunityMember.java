package com.project.mindful.models;

import com.project.mindful.accounts.internal.models.User;

import com.project.mindful.enums.CommunityRole;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "community_members")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommunityMember {

    @EmbeddedId
    private CommunityMemberKey id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("communityId")
    @JoinColumn(name = "community_id")
    private Community community;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    @Builder.Default
    private CommunityRole role = CommunityRole.MEMBER;

    @Builder.Default
    private Instant joinedAt = Instant.now();
}