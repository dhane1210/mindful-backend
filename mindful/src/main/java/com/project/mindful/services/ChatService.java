package com.project.mindful.services;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.accounts.internal.models.User;
import java.util.List;

public interface ChatService {
    ChatMessageDto saveMessage(ChatMessageDto request, User sender);
    List<ChatMessageDto> getMessagesByRoomId(String roomId, long callerId);
    List<ChatMessageDto> getMessagesByCommunityId(long communityId, long callerId);
    List<ChatMessageDto> getMessagesByUserId(long userId, long callerId);
}
