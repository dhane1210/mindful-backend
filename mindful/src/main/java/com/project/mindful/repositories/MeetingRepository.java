package com.project.mindful.repositories;

import com.project.mindful.models.Meeting;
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