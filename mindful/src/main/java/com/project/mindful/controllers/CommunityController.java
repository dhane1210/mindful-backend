package com.project.mindful.controllers;

import com.project.mindful.dtos.CommunityDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.models.Community;
import com.project.mindful.models.User;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.CommunityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/communities")
@RequiredArgsConstructor
public class CommunityController {
    private final CommunityService communityService;
    private final UserRepository userRepository;

    @PostMapping
    public ResponseEntity<CommunityDto> create(@RequestBody CommunityDto dto, Principal principal) {
        String email = principal.getName(); // this is the username from the JWT
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        dto.setCreatedBy(user.getId()); // Inject the ID from authenticated user
        return ResponseEntity.ok(communityService.createCommunity(dto));
    }

    @PostMapping("/{communityId}/join")
    public ResponseEntity<?> joinCommunity(@PathVariable Long communityId, Principal principal) {
        String email = principal.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        communityService.joinCommunity(communityId, user.getId());
        return ResponseEntity.ok("Joined community successfully");
    }


    @PostMapping("/{communityId}/join/{userId}")
    public ResponseEntity<?> joinCommunity(@PathVariable Long communityId, @PathVariable Long userId) {
        communityService.joinCommunity(communityId, userId);
        return ResponseEntity.ok("Joined successfully");
    }

    @GetMapping
    public ResponseEntity<List<CommunityDto>> listAll() {
        return ResponseEntity.ok(communityService.getAllCommunities());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommunityDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(communityService.getCommunity(id));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<CommunityDto>> getDoctorCommunities(Principal principal) {
        String email = principal.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(communityService.getCommunitiesByCreator(user.getId()));
    }

    @GetMapping("/joined")
    public ResponseEntity<List<CommunityDto>> getUserJoinedCommunities(Principal principal) {
        String email = principal.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(communityService.getCommunitiesByUserMembership(user.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCommunity(@PathVariable Long id, Principal principal) {
        String email = principal.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Community community = communityService.getCommunityEntity(id);

        // Only community creator can delete
        if (!community.getCreatedBy().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        communityService.deleteCommunity(id);
        return ResponseEntity.ok("Community deleted successfully");
    }

    @GetMapping("/{communityId}/members")
    public ResponseEntity<List<UserDto>> getCommunityMembers(@PathVariable Long communityId) {
        return ResponseEntity.ok(communityService.getCommunityMembers(communityId));
    }

    @DeleteMapping("/{communityId}/members/{userId}")
    public ResponseEntity<?> removeCommunityMember(
            @PathVariable Long communityId,
            @PathVariable Long userId,
            Principal principal) {

        String email = principal.getName();
        User currentUser = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Community community = communityService.getCommunityEntity(communityId);

        // Only community creator can remove members
        if (!community.getCreatedBy().getId().equals(currentUser.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        communityService.removeMember(communityId, userId);
        return ResponseEntity.ok("Member removed successfully");
    }

    // In CommunityController.java
    @GetMapping("/search")
    public ResponseEntity<List<CommunityDto>> searchCommunities(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String name) {

        List<CommunityDto> communities = communityService.searchCommunities(tag, name);
        return ResponseEntity.ok(communities);
    }


}
