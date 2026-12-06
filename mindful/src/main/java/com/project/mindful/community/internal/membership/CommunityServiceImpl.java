package com.project.mindful.community.internal.membership;

import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.accounts.AccountLookup;
import com.project.mindful.accounts.DoctorRanking;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommunityServiceImpl implements CommunityService {

    private final CommunityRepository communityRepository;
    private final CommunityMemberRepository memberRepository;
    private final AccountLookup accounts;
    private final DoctorRanking doctorRanking;

    @Override
    public CommunityDto createCommunity(CommunityDto dto) {
        Community community = new Community();
        community.setName(dto.getName());
        community.setDescription(dto.getDescription());
        community.setTopicTag(dto.getTopicTag());

        Account creator = accounts.findById(dto.getCreatedBy())
                .orElseThrow(() -> new RuntimeException("User not found"));

        community.setCreatedById(creator.id());

        Community saved = communityRepository.save(community);

        // ✅ Update doctor ranking using existing service
        if (creator.doctor()) {
            doctorRanking.creditCommunityCreation(creator.id());
        }


        return mapToDto(saved);
    }

    @Override
    public List<CommunityDto> getAllCommunities() {
        return communityRepository.findAll().stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    public CommunityDto getCommunity(Long id) {
        return communityRepository.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new RuntimeException("Community not found"));
    }

    @Override
    public void joinCommunity(Long communityId, Long userId) {
        Community community = getCommunityEntity(communityId);
        Account user = accounts.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Check if user is already a member
        CommunityMemberKey key = new CommunityMemberKey(communityId, userId);
        if (memberRepository.existsById(key)) {
            throw new RuntimeException("User is already a member of this community");
        }

        // Create new community member
        CommunityMember member = CommunityMember.builder()
                .id(key)
                .community(community)
                .role(CommunityRole.MEMBER)
                .joinedAt(Instant.now())
                .build();

        memberRepository.save(member);
    }

    public void leaveCommunity(Long communityId, Long userId) {

    }

//    @Override
//    public List<RosterUserDto> getCommunityMembers(Long communityId) {
//        return memberRepository.findById_CommunityId(communityId).stream()
//                .map(member -> modelMapper.map(member.getUser(), UserDto.class))
//                .toList();
//    }

    @Override
    public List<CommunityDto> getCommunitiesByCreator(Long userId) {
        List<Community> communities = communityRepository.findAll()
                .stream()
                .filter(c -> c.getCreatedById().equals(userId))
                .toList();

        return communities.stream().map(this::mapToDto).toList();
    }

    @Override
    public List<CommunityDto> getCommunitiesByUserMembership(Long userId) {
        return memberRepository.findById_UserId(userId).stream()
                .map(m -> mapToDto(m.getCommunity()))
                .toList();
    }

    // ✅ Manual DTO mapper (avoids ModelMapper issue with HibernateProxy)
    private CommunityDto mapToDto(Community community) {
        CommunityDto dto = new CommunityDto();
        dto.setId(community.getId());
        dto.setName(community.getName());
        dto.setDescription(community.getDescription());
        dto.setTopicTag(community.getTopicTag());
        dto.setCreatedBy(community.getCreatedById()); // safely extract ID
        dto.setCreatedAt(community.getCreatedAt());
        return dto;
    }

    @Override
    public Community getCommunityEntity(Long id) {
        return communityRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Community not found"));
    }

    @Override
    public List<RosterUserDto> getCommunityMembers(Long communityId, Long callerId) {
        Community community = communityRepository.findById(communityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Long creatorId = community.getCreatedById();
        boolean callerIsCreator = creatorId != null && creatorId.equals(callerId);
        if (!callerIsCreator && !memberRepository.existsById_CommunityIdAndId_UserId(communityId, callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return community.getMembers().stream()
                .map(member -> accounts.findById(member.getId().getUserId()).orElseThrow())
                .map(RosterUserDto::from)
                .collect(Collectors.toList());
    }

    @Override
    public void removeMember(Long communityId, Long userId) {
        CommunityMemberKey key = new CommunityMemberKey(communityId, userId);
        memberRepository.deleteById(key);
    }

    @Override
    public void deleteCommunity(Long id) {
        communityRepository.deleteById(id);
    }

    @Override
    public List<CommunityDto> searchCommunities(String tag, String name) {
        List<Community> communities = communityRepository.findAll();

        return communities.stream()
                .filter(community -> {
                    boolean matches = true;
                    if (tag != null && !tag.trim().isEmpty()) {
                        matches = community.getTopicTag() != null &&
                                community.getTopicTag().toLowerCase().contains(tag.toLowerCase());
                    }
                    if (name != null && !name.trim().isEmpty()) {
                        matches = matches && community.getName().toLowerCase().contains(name.toLowerCase());
                    }
                    return matches;
                })
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }
}
