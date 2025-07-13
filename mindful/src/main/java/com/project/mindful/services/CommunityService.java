package com.project.mindful.services;

import com.project.mindful.dtos.CommunityDto;
import com.project.mindful.dtos.UserDto;

import java.util.List;

public interface CommunityService {
    CommunityDto createCommunity(CommunityDto dto);
    List<CommunityDto> getAllCommunities();
    CommunityDto getCommunity(Long id);
    void joinCommunity(Long communityId, Long userId);
    void leaveCommunity(Long communityId, Long userId);
    List<UserDto> getCommunityMembers(Long communityId);
}
