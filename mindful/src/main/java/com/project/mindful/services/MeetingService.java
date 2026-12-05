package com.project.mindful.services;

import com.project.mindful.dtos.MeetingDto;
import com.project.mindful.dtos.RosterUserDto;
import com.project.mindful.enums.RsvpStatus;

import java.util.List;

public interface MeetingService {
    MeetingDto createMeeting(MeetingDto dto);
    List<MeetingDto> getCommunityMeetings(Long communityId, Long callerId);
    MeetingDto getMeetingByMeetingId(String meetingId, Long callerId);
    void joinMeeting(Long meetingId, Long userId);
    void leaveMeeting(Long meetingId, Long userId);
    List<RosterUserDto> getMeetingAttendees(Long meetingId, Long callerId);
    Integer getAttendeeCount(Long meetingId);
}