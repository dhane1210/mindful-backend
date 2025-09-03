package com.project.mindful.services;


import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.models.ChatMessage;

import java.util.List;

public interface ChatService {
    ChatMessage saveMessage(ChatMessageDto chatMessageDto);
    List<ChatMessageDto> getMessagesByRoomId(String roomId);
    List<ChatMessageDto> getMessagesByCommunityId(Long communityId);
    List<ChatMessageDto> getMessagesByUserId(Long userId);
}
