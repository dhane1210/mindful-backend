package com.project.mindful.repositories;

import com.project.mindful.models.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByRoomIdOrderByCreatedAtAsc(String roomId);

    List<ChatMessage> findTop100ByRoomIdOrderByCreatedAtDesc(String roomId);

    @Query("SELECT COUNT(DISTINCT cm.user.id) FROM ChatMessage cm WHERE cm.roomId = :roomId AND cm.createdAt > CURRENT_TIMESTAMP - 5 * 60 * 1000")
    Long countActiveUsersInRoom(@Param("roomId") String roomId);

    long countByRoomId(String roomId);
}