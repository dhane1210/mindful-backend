package com.project.mindful.community.internal.membership;

import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.accounts.AccountLookup;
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
    private final AccountLookup accounts;

    @PostMapping
    public ResponseEntity<CommunityDto> create(@RequestBody CommunityDto dto, Principal principal) {
        String email = principal.getName();
        Account user = accounts.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        dto.setCreatedBy(user.id());
        return ResponseEntity.ok(communityService.createCommunity(dto));
    }

    @PostMapping("/{communityId}/join")
    public ResponseEntity<?> joinCommunity(@PathVariable Long communityId, Principal principal) {
        String email = principal.getName();
        Account user = accounts.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        communityService.joinCommunity(communityId, user.id());
        return ResponseEntity.ok("Joined community successfully");
    }


    @PostMapping("/{communityId}/join/{userId}")
    public ResponseEntity<?> joinCommunity(@PathVariable Long communityId, @PathVariable Long userId, Principal principal) {
        Long callerId = callerId(principal);
        if (!callerId.equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        communityService.joinCommunity(communityId, callerId);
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
        Account user = accounts.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(communityService.getCommunitiesByCreator(user.id()));
    }

    @GetMapping("/joined")
    public ResponseEntity<List<CommunityDto>> getUserJoinedCommunities(Principal principal) {
        String email = principal.getName();
        Account user = accounts.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(communityService.getCommunitiesByUserMembership(user.id()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCommunity(@PathVariable Long id, Principal principal) {
        String email = principal.getName();
        Account user = accounts.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Community community = communityService.getCommunityEntity(id);

        if (!community.getCreatedById().equals(user.id())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        communityService.deleteCommunity(id);
        return ResponseEntity.ok("Community deleted successfully");
    }

    @GetMapping("/{communityId}/members")
    public ResponseEntity<List<RosterUserDto>> getCommunityMembers(@PathVariable Long communityId, Principal principal) {
        return ResponseEntity.ok(communityService.getCommunityMembers(communityId, callerId(principal)));
    }

    private Long callerId(Principal principal) {
        return accounts.findByEmail(principal.getName())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .id();
    }

    @DeleteMapping("/{communityId}/members/{userId}")
    public ResponseEntity<?> removeCommunityMember(
            @PathVariable Long communityId,
            @PathVariable Long userId,
            Principal principal) {

        String email = principal.getName();
        Account currentUser = accounts.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Community community = communityService.getCommunityEntity(communityId);

        if (!community.getCreatedById().equals(currentUser.id())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        communityService.removeMember(communityId, userId);
        return ResponseEntity.ok("Member removed successfully");
    }

    @GetMapping("/search")
    public ResponseEntity<List<CommunityDto>> searchCommunities(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String name) {

        List<CommunityDto> communities = communityService.searchCommunities(tag, name);
        return ResponseEntity.ok(communities);
    }


}
