package com.project.mindful.repositories;

import com.project.mindful.models.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByRoomIdOrderByTimestampAsc(String roomId);
    List<ChatMessage> findByCommunityIdOrderByTimestampAsc(Long communityId);

    @Query("SELECT cm FROM ChatMessage cm WHERE cm.communityId = :communityId AND cm.timestamp >= :since ORDER BY cm.timestamp ASC")
    List<ChatMessage> findByCommunityIdSince(@Param("communityId") Long communityId, @Param("since") Instant since);

    List<ChatMessage> findByUserIdOrderByTimestampDesc(Long userId);
}