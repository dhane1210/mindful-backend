package com.project.mindful.services.impl;

import com.project.mindful.dtos.MeetingDto;
import com.project.mindful.dtos.RosterUserDto;
import com.project.mindful.enums.RsvpStatus;
import com.project.mindful.models.*;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.MeetingAttendeeRepository;
import com.project.mindful.repositories.MeetingRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.MeetingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MeetingServiceImpl implements MeetingService {
    private final MeetingRepository meetingRepository;
    private final MeetingAttendeeRepository attendeeRepository;
    private final CommunityRepository communityRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final com.project.mindful.services.CommunityAccess communityAccess;

    @Override
    public MeetingDto createMeeting(MeetingDto dto) {
        Community community = communityRepository.findById(dto.getCommunityId())
                .orElseThrow(() -> new RuntimeException("Community not found"));

        User host = userRepository.findById(dto.getHostId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Generate unique meeting ID
        String meetingId = UUID.randomUUID().toString();

        Meeting meeting = Meeting.builder()
                .community(community)
                .host(host)
                .title(dto.getTitle())
                .description(dto.getDescription())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .meetingId(meetingId)
                .build();

        Meeting savedMeeting = meetingRepository.save(meeting);
        return convertToDto(savedMeeting);
    }

    @Override
    public List<MeetingDto> getCommunityMeetings(Long communityId, Long callerId) {
        return meetingRepository.findByCommunityIdAndIsActiveTrue(communityId).stream()
                .map(meeting -> hasCommunityAccess(meeting, callerId) ? convertToDto(meeting)
                        : MeetingDto.builder().id(meeting.getId()).communityId(communityId)
                        .startTime(meeting.getStartTime()).endTime(meeting.getEndTime())
                        .isActive(meeting.getIsActive()).build())
                .collect(Collectors.toList());
    }

    @Override
    public MeetingDto getMeetingByMeetingId(String meetingId, Long callerId) {
        Meeting meeting = meetingRepository.findByMeetingId(meetingId)
                .orElseThrow(() -> new RuntimeException("Meeting not found"));
        if (!hasCommunityAccess(meeting, callerId)
                && (callerId == null || attendeeRepository.findByMeetingIdAndUserId(meeting.getId(), callerId)
                        .filter(attendee -> attendee.getLeftAt() == null).isEmpty())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return convertToDto(meeting);
    }

    @Override
    public void joinMeeting(Long meetingId, Long userId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new RuntimeException("Meeting not found"));

        if (!hasCommunityAccess(meeting, userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Check if user already joined
        Optional<MeetingAttendee> existingAttendee = attendeeRepository.findByMeetingIdAndUserId(meetingId, userId);
        if (existingAttendee.isPresent()) {
            MeetingAttendee attendee = existingAttendee.get();
            if (attendee.getLeftAt() != null) {
                attendee.setLeftAt(null);
                attendeeRepository.save(attendee);
            }
            return;
        }

        MeetingAttendee attendee = MeetingAttendee.builder()
                .meeting(meeting)
                .user(user)
                .build();

        attendeeRepository.save(attendee);
    }

    @Override
    public void leaveMeeting(Long meetingId, Long userId) {
        MeetingAttendee attendee = attendeeRepository.findByMeetingIdAndUserId(meetingId, userId)
                .orElseThrow(() -> new RuntimeException("Attendee not found"));

        attendee.setLeftAt(Instant.now());
        attendeeRepository.save(attendee);
    }

    @Override
    public List<RosterUserDto> getMeetingAttendees(Long meetingId, Long callerId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        if (!meeting.getHost().getId().equals(callerId)
                && attendeeRepository.findByMeetingIdAndUserId(meetingId, callerId)
                        .filter(attendee -> attendee.getLeftAt() == null).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return attendeeRepository.findByMeetingId(meetingId).stream()
                .filter(attendee -> attendee.getLeftAt() == null)
                .map(attendee -> RosterUserDto.from(attendee.getUser()))
                .collect(Collectors.toList());
    }

    @Override
    public Integer getAttendeeCount(Long meetingId) {
        return attendeeRepository.countByMeetingId(meetingId);
    }

    private MeetingDto convertToDto(Meeting meeting) {
        MeetingDto dto = modelMapper.map(meeting, MeetingDto.class);
        dto.setHostName(meeting.getHost().getDisplayUsername());
        dto.setAttendeeCount(getAttendeeCount(meeting.getId()));
        return dto;
    }
    private boolean hasCommunityAccess(Meeting meeting, Long callerId) {
        return callerId != null && (meeting.getHost().getId().equals(callerId)
                || communityAccess.permits(meeting.getCommunity().getId(), callerId));
    }
}
