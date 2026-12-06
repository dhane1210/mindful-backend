package com.project.mindful.community.internal.meetings;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, Long> {
    List<Meeting> findByCommunityIdAndIsActiveTrue(Long communityId);
    Optional<Meeting> findByMeetingId(String meetingId);
    List<Meeting> findByHostIdAndIsActiveTrue(Long hostId);
}