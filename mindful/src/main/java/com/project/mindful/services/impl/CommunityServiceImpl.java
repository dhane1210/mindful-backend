package com.project.mindful.services.impl;

import com.project.mindful.dtos.CommunityDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.models.Community;
import com.project.mindful.models.CommunityMember;
import com.project.mindful.models.CommunityMemberKey;
import com.project.mindful.models.User;
import com.project.mindful.repositories.CommunityMemberRepository;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.CommunityService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityServiceImpl implements CommunityService {

    private final CommunityRepository communityRepository;
    private final CommunityMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    public CommunityDto createCommunity(CommunityDto dto) {
        Community community = new Community();
        community.setName(dto.getName());
        community.setDescription(dto.getDescription());
        community.setTopicTag(dto.getTopicTag());

        User creator = userRepository.findById(dto.getCreatedBy())
                .orElseThrow(() -> new RuntimeException("User not found"));

        community.setCreatedBy(creator);

        Community saved = communityRepository.save(community);

        // Manual response mapping
        CommunityDto response = new CommunityDto();
        response.setId(saved.getId());
        response.setName(saved.getName());
        response.setDescription(saved.getDescription());
        response.setTopicTag(saved.getTopicTag());
        response.setCreatedBy(saved.getCreatedBy().getId()); // Extract ID manually
        response.setCreatedAt(saved.getCreatedAt());

        return response;
    }


    @Override
    public List<CommunityDto> getAllCommunities() {
        return communityRepository.findAll().stream()
                .map(c -> modelMapper.map(c, CommunityDto.class))
                .toList();
    }

    @Override
    public CommunityDto getCommunity(Long id) {
        return communityRepository.findById(id)
                .map(c -> modelMapper.map(c, CommunityDto.class))
                .orElseThrow(() -> new RuntimeException("Community not found"));
    }

    @Override
    public void joinCommunity(Long communityId, Long userId) {
        if (memberRepository.existsByCommunityIdAndUserId(communityId, userId)) return;

        CommunityMember member = new CommunityMember();
        member.setId(new CommunityMemberKey(communityId, userId));
        member.setCommunity(communityRepository.findById(communityId).orElseThrow());
        member.setUser(userRepository.findById(userId).orElseThrow());

        memberRepository.save(member);
    }

    @Override
    public void leaveCommunity(Long communityId, Long userId) {
        memberRepository.deleteByCommunityIdAndUserId(communityId, userId);
    }

    @Override
    public List<UserDto> getCommunityMembers(Long communityId) {
        return memberRepository.findByCommunityId(communityId).stream()
                .map(member -> modelMapper.map(member.getUser(), UserDto.class))
                .toList();
    }
}
