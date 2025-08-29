package com.project.mindful.services;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.models.User;

import java.util.List;

public interface ChatService {
    ChatMessageDto saveMessage(ChatMessageDto messageDto, User user);
    List<ChatMessageDto> getChatHistory(String roomId);
    List<ChatMessageDto> getRecentMessages(String roomId, int limit);
    Long getActiveUsersCount(String roomId);
    void deleteMessage(Long messageId);
}
