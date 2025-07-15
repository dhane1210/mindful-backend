package com.project.mindful.services;

import com.project.mindful.dtos.CommunityDto;
import com.project.mindful.dtos.UserDto;

import java.util.List;

public interface CommunityService {
    CommunityDto createCommunity(CommunityDto dto);
    List<CommunityDto> getAllCommunities();
    List<CommunityDto> getCommunitiesByCreator(Long creatorId); // ✅ ADD THIS
    CommunityDto getCommunity(Long id);
    void joinCommunity(Long communityId, Long userId);
    void leaveCommunity(Long communityId, Long userId);
    List<UserDto> getCommunityMembers(Long communityId);
    List<CommunityDto> getCommunitiesByUserMembership(Long userId);

}
