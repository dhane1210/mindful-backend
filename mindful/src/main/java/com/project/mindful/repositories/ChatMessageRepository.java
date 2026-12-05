package com.project.mindful.repositories;

import com.project.mindful.models.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByCommunityIdAndRoomIdOrderByTimestampAsc(Long communityId, String roomId);
    List<ChatMessage> findByUserIdOrderByTimestampDesc(Long userId);
}
