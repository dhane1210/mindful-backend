package com.project.mindful.services;

import com.project.mindful.dtos.MeetingDto;
import com.project.mindful.dtos.UserDto;
import com.project.mindful.enums.RsvpStatus;

import java.util.List;

public interface MeetingService {
    MeetingDto createMeeting(MeetingDto dto);
    List<MeetingDto> getCommunityMeetings(Long communityId);
    MeetingDto getMeetingByMeetingId(String meetingId);
    void joinMeeting(Long meetingId, Long userId);
    void leaveMeeting(Long meetingId, Long userId);
    List<UserDto> getMeetingAttendees(Long meetingId);
    Integer getAttendeeCount(Long meetingId);
}