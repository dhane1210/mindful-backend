package com.project.mindful.services;

import com.project.mindful.dtos.MeetingDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.enums.RsvpStatus;

import java.util.List;

public interface MeetingService {
    MeetingDto createMeeting(MeetingDto dto);
    List<MeetingDto> getMeetingsByCommunity(Long communityId);
//    void rsvpToMeeting(Long meetingId, Long userId, RsvpStatus status);
    List<UserDto> getMeetingAttendees(Long meetingId);
}
