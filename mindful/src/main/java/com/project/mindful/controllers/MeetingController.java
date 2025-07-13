package com.project.mindful.controllers;

import com.project.mindful.dtos.MeetingDto;
import com.project.mindful.services.MeetingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/meetings")
@RequiredArgsConstructor
public class MeetingController {

    private final MeetingService meetingService;

    @PostMapping
    public ResponseEntity<MeetingDto> schedule(@RequestBody MeetingDto dto) {
        return ResponseEntity.ok(meetingService.createMeeting(dto));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<List<MeetingDto>> getCommunityMeetings(@PathVariable Long communityId) {
        return ResponseEntity.ok(meetingService.getMeetingsByCommunity(communityId));
    }
}
