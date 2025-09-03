package com.project.mindful.repositories;

import com.project.mindful.models.MeetingAttendee;
import com.project.mindful.models.MeetingAttendeeKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MeetingAttendeeRepository extends JpaRepository<MeetingAttendee, Long> {
    Optional<MeetingAttendee> findByMeetingIdAndUserId(Long meetingId, Long userId);
    List<MeetingAttendee> findByMeetingId(Long meetingId);
    Integer countByMeetingId(Long meetingId);
}