package com.project.mindful.community.internal.meetings;

import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.community.internal.membership.Community;

import com.project.mindful.community.internal.membership.RosterUserDto;
import com.project.mindful.community.internal.membership.CommunityRepository;
import com.project.mindful.accounts.AccountLookup;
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
    private final AccountLookup accounts;
    private final ModelMapper modelMapper;
    private final com.project.mindful.community.CommunityQueries communityAccess;

    @Override
    public MeetingDto createMeeting(MeetingDto dto) {
        if (dto.getCommunityId() == null || dto.getHostId() == null
                || !communityAccess.permits(dto.getCommunityId(), dto.getHostId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Community community = communityRepository.findById(dto.getCommunityId())
                .orElseThrow(() -> new RuntimeException("Community not found"));

        Account host = accounts.findById(dto.getHostId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Generate unique meeting ID
        String meetingId = UUID.randomUUID().toString();

        Meeting meeting = Meeting.builder()
                .community(community)
                .hostId(host.id())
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

        Account user = accounts.findById(userId)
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
                .userId(user.id())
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
        if (!meeting.getHostId().equals(callerId)
                && attendeeRepository.findByMeetingIdAndUserId(meetingId, callerId)
                        .filter(attendee -> attendee.getLeftAt() == null).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return attendeeRepository.findByMeetingId(meetingId).stream()
                .filter(attendee -> attendee.getLeftAt() == null)
                .map(attendee -> RosterUserDto.from(accounts.findById(attendee.getUserId()).orElseThrow()))
                .collect(Collectors.toList());
    }

    @Override
    public Integer getAttendeeCount(Long meetingId) {
        return attendeeRepository.countByMeetingId(meetingId);
    }

    private MeetingDto convertToDto(Meeting meeting) {
        MeetingDto dto = modelMapper.map(meeting, MeetingDto.class);
        dto.setHostName(accounts.findById(meeting.getHostId()).orElseThrow().displayName());
        dto.setAttendeeCount(getAttendeeCount(meeting.getId()));
        return dto;
    }
    private boolean hasCommunityAccess(Meeting meeting, Long callerId) {
        return callerId != null && (meeting.getHostId().equals(callerId)
                || communityAccess.permits(meeting.getCommunity().getId(), callerId));
    }
}
