package com.project.mindful.controllers;

import com.project.mindful.dtos.CommunityDto;
import com.project.mindful.services.CommunityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/communities")
@RequiredArgsConstructor
public class CommunityController {
    private final CommunityService communityService;

    @PostMapping
    public ResponseEntity<CommunityDto> create(@RequestBody CommunityDto dto) {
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
}
