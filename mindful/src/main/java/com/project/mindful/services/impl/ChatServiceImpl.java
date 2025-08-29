package com.project.mindful.services.impl;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.models.ChatMessage;
import com.project.mindful.models.User;
import com.project.mindful.repositories.ChatMessageRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;

    @Override
    public ChatMessageDto saveMessage(ChatMessageDto messageDto, User user) {
        ChatMessage message = ChatMessage.builder()
                .roomId(messageDto.getRoomId())
                .user(user)
                .content(messageDto.getContent())
                .type(messageDto.getType())
                .build();

        ChatMessage savedMessage = chatMessageRepository.save(message);
        return ChatMessageDto.fromEntity(savedMessage);
    }

    @Override
    public List<ChatMessageDto> getChatHistory(String roomId) {
        return chatMessageRepository.findByRoomIdOrderByCreatedAtAsc(roomId).stream()
                .map(ChatMessageDto::fromEntity)
                .toList();
    }

    @Override
    public List<ChatMessageDto> getRecentMessages(String roomId, int limit) {
        return chatMessageRepository.findTop100ByRoomIdOrderByCreatedAtDesc(roomId).stream()
                .map(ChatMessageDto::fromEntity)
                .limit(limit)
                .toList();
    }

    @Override
    public Long getActiveUsersCount(String roomId) {
        return chatMessageRepository.countActiveUsersInRoom(roomId);
    }

    @Override
    public void deleteMessage(Long messageId) {
        chatMessageRepository.deleteById(messageId);
    }
}
