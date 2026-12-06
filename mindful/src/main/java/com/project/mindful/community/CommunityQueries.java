package com.project.mindful.community;

import com.project.mindful.community.internal.membership.CommunityMemberRepository;
import com.project.mindful.community.internal.membership.CommunityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CommunityQueries {
    private final CommunityRepository communityRepository;
    private final CommunityMemberRepository memberRepository;

    public boolean permits(long communityId, long userId) {
        return communityRepository.findById(communityId)
                .map(community -> (community.getCreatedById() != null
                        && community.getCreatedById().equals(userId))
                        || memberRepository.existsById_CommunityIdAndId_UserId(communityId, userId))
                .orElse(false);
    }

    public Optional<CommunitySummary> findById(long communityId) {
        return communityRepository.findById(communityId)
                .map(community -> new CommunitySummary(community.getId(), community.getCreatedById()));
    }

    @Transactional(readOnly = true)
    public List<CommunityMembership> membershipsByCreator(long creatorId) {
        return communityRepository.findByCreatedById(creatorId).stream()
                .map(community -> new CommunityMembership(community.getId(), community.getMembers().stream()
                        .map(member -> member.getId().getUserId()).toList()))
                .toList();
    }

    public record CommunitySummary(Long id, Long creatorId) {}

    public record CommunityMembership(Long communityId, List<Long> memberIds) {
        public CommunityMembership {
            memberIds = List.copyOf(memberIds);
        }
    }
}
