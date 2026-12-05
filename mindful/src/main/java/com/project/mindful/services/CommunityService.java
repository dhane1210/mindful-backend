package com.project.mindful.services;

import com.project.mindful.dtos.CommunityDto;
import com.project.mindful.dtos.RosterUserDto;
import com.project.mindful.models.Community;

import java.util.List;

public interface CommunityService {
    CommunityDto createCommunity(CommunityDto dto);
    List<CommunityDto> getAllCommunities();
    List<CommunityDto> getCommunitiesByCreator(Long creatorId);
    CommunityDto getCommunity(Long id);
    void joinCommunity(Long communityId, Long userId);
    List<RosterUserDto> getCommunityMembers(Long communityId, Long callerId);
    List<CommunityDto> getCommunitiesByUserMembership(Long userId);
    Community getCommunityEntity(Long id);
    void deleteCommunity(Long id);
    void removeMember(Long communityId, Long userId);

    List<CommunityDto> searchCommunities(String tag, String name);
}
