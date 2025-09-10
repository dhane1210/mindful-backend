package com.project.mindful.services;

import com.project.mindful.dtos.CommunityDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.models.Community;

import java.util.List;

public interface CommunityService {
    CommunityDto createCommunity(CommunityDto dto);
    List<CommunityDto> getAllCommunities();
    List<CommunityDto> getCommunitiesByCreator(Long creatorId);
    CommunityDto getCommunity(Long id);
    void joinCommunity(Long communityId, Long userId);
    void leaveCommunity(Long communityId, Long userId);
    List<UserDto> getCommunityMembers(Long communityId);
    List<CommunityDto> getCommunitiesByUserMembership(Long userId);
    Community getCommunityEntity(Long id);
    void deleteCommunity(Long id);
    void removeMember(Long communityId, Long userId);

    List<CommunityDto> searchCommunities(String tag, String name);
}
