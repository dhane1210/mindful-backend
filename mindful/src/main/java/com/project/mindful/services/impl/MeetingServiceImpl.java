package com.project.mindful.services.impl;

import com.project.mindful.dtos.MeetingDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.enums.RsvpStatus;
import com.project.mindful.models.Meeting;
import com.project.mindful.models.MeetingAttendee;
import com.project.mindful.models.MeetingAttendeeKey;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.MeetingAttendeeRepository;
import com.project.mindful.repositories.MeetingRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.MeetingService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MeetingServiceImpl implements MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingAttendeeRepository attendeeRepository;
    private final CommunityRepository communityRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    public MeetingDto createMeeting(MeetingDto dto) {
        Meeting meeting = modelMapper.map(dto, Meeting.class);
        meeting.setCommunity(communityRepository.findById(dto.getCommunityId()).orElseThrow());
        meeting.setHost(userRepository.findById(dto.getHostId()).orElseThrow());
        return modelMapper.map(meetingRepository.save(meeting), MeetingDto.class);
    }

    @Override
    public List<MeetingDto> getMeetingsByCommunity(Long communityId) {
        return meetingRepository.findByCommunityId(communityId).stream()
                .map(m -> modelMapper.map(m, MeetingDto.class))
                .toList();
    }

//    @Override
//    public void rsvpToMeeting(Long meetingId, Long userId, RsvpStatus status) {
//        MeetingAttendee attendee = attendeeRepository.findByMeetingIdAndUserId(meetingId, userId)
//                .orElse(new MeetingAttendee(new MeetingAttendeeKey(meetingId, userId),
//                        meetingRepository.findById(meetingId).orElseThrow(),
//                        userRepository.findById(userId).orElseThrow(),
//                        status));
//        attendee.setRsvpStatus(status);
//        attendeeRepository.save(attendee);
//    }

    @Override
    public List<UserDto> getMeetingAttendees(Long meetingId) {
        return attendeeRepository.findByMeetingId(meetingId).stream()
                .map(a -> modelMapper.map(a.getUser(), UserDto.class))
                .toList();
    }
}
