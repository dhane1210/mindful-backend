package com.project.mindful.controllers;

import com.project.mindful.dtos.CommunityDto;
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

//    @DeleteMapping("/{id}")
//    public ResponseEntity<?> deleteCommunity(@PathVariable Long id, Principal principal) {
//        String email = principal.getName();
//        User user = userRepository.findByEmail(email)
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        Community community = communityService.getCommunity(id);
//
//        // Only community creator can delete
//        if (!community.getCreatedBy().equals(user.getId())) {
//            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
//        }
//
//        communityService.deleteCommunity(id);
//        return ResponseEntity.ok("Community deleted successfully");
//    }


}
