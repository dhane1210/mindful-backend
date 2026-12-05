package com.project.mindful.services;

import com.project.mindful.repositories.CommunityMemberRepository;
import com.project.mindful.repositories.CommunityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CommunityAccess {
    private final CommunityRepository communityRepository;
    private final CommunityMemberRepository memberRepository;

    public boolean permits(long communityId, long userId) {
        return communityRepository.findById(communityId)
                .map(community -> (community.getCreatedBy() != null
                        && community.getCreatedBy().getId().equals(userId))
                        || memberRepository.existsByCommunityIdAndUserId(communityId, userId))
                .orElse(false);
    }
}
