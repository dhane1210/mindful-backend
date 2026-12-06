package com.project.mindful.controllers;

import com.project.mindful.dtos.MeetingDto;
import com.project.mindful.dtos.RosterUserDto;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.MeetingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.security.Principal;
import com.project.mindful.accounts.RequestAccount;

@RestController
@RequestMapping("/api/meetings")
@RequiredArgsConstructor
public class MeetingController {

    private final MeetingService meetingService;
    private final RequestAccount accounts;
    private final UserRepository userRepository;


    @PostMapping
    public ResponseEntity<MeetingDto> createMeeting(@RequestBody MeetingDto dto,
                                                     @AuthenticationPrincipal UserDetails userDetails) {
        dto.setHostId(getUserIdFromPrincipal(userDetails));
        return ResponseEntity.ok(meetingService.createMeeting(dto));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<List<MeetingDto>> getCommunityMeetings(@PathVariable Long communityId, Principal principal) {
        return ResponseEntity.ok(meetingService.getCommunityMeetings(communityId, accounts.id(principal)));
    }

    @GetMapping("/{meetingId}")
    public ResponseEntity<MeetingDto> getMeeting(@PathVariable String meetingId, Principal principal) {
        return ResponseEntity.ok(meetingService.getMeetingByMeetingId(meetingId, accounts.id(principal)));
    }

    @PostMapping("/{meetingId}/join")
    public ResponseEntity<Void> joinMeeting(@PathVariable Long meetingId,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserIdFromPrincipal(userDetails);
        meetingService.joinMeeting(meetingId, userId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{meetingId}/leave")
    public ResponseEntity<Void> leaveMeeting(@PathVariable Long meetingId,
                                             @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserIdFromPrincipal(userDetails);
        meetingService.leaveMeeting(meetingId, userId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{meetingId}/attendees")
    public ResponseEntity<List<RosterUserDto>> getAttendees(@PathVariable Long meetingId,
                                                            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(meetingService.getMeetingAttendees(meetingId, getUserIdFromPrincipal(userDetails)));
    }

    private Long getUserIdFromPrincipal(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();
    }
}
