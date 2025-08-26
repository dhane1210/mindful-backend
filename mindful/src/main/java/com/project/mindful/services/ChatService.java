package com.project.mindful.services;

import com.corundumstudio.socketio.SocketIOServer;
import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.models.User;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final SocketIOServer socketServer;
    private final UserRepository userRepository;
    private final CommunityRepository communityRepository;

    public void sendMessageToCommunity(Long communityId, ChatMessageDto message) {
        socketServer.getBroadcastOperations()
                .sendEvent("community_chat_" + communityId, message);
    }

    public void handleUserJoin(Long communityId, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        ChatMessageDto joinMessage = ChatMessageDto.builder()
                .type(ChatMessageDto.MessageType.JOIN)
                .communityId(communityId)
                .userId(userId)
                .username(user.getUsername())
                .content(user.getUsername() + " joined the chat")
                .timestamp(Instant.now())
                .build();

        sendMessageToCommunity(communityId, joinMessage);
    }

    public void handleUserLeave(Long communityId, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        ChatMessageDto leaveMessage = ChatMessageDto.builder()
                .type(ChatMessageDto.MessageType.LEAVE)
                .communityId(communityId)
                .userId(userId)
                .username(user.getUsername())
                .content(user.getUsername() + " left the chat")
                .timestamp(Instant.now())
                .build();

        sendMessageToCommunity(communityId, leaveMessage);
    }
}
