package com.project.mindful.community.internal.chat;

import com.project.mindful.accounts.AccountLookup.Account;
import java.util.List;

public interface ChatService {
    ChatMessageDto saveMessage(ChatMessageDto request, Account sender);
    List<ChatMessageDto> getMessagesByRoomId(String roomId, long callerId);
    List<ChatMessageDto> getMessagesByCommunityId(long communityId, long callerId);
    List<ChatMessageDto> getMessagesByUserId(long userId, long callerId);
}
