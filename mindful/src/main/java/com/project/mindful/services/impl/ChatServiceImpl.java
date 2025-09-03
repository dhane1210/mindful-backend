package com.project.mindful.services.impl;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.models.ChatMessage;
import com.project.mindful.repositories.ChatMessageRepository;
import com.project.mindful.services.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final ChatMessageRepository chatMessageRepository;

    @Override
    public ChatMessage saveMessage(ChatMessageDto chatMessageDto) {
        ChatMessage chatMessage = ChatMessage.builder()
                .roomId(chatMessageDto.getRoomId())
                .userId(chatMessageDto.getUserId())
                .username(chatMessageDto.getUsername())
                .message(chatMessageDto.getMessage())
                .timestamp(chatMessageDto.getTimestamp() != null ? chatMessageDto.getTimestamp() : Instant.now())
                .communityId(chatMessageDto.getCommunityId())
                .build();

        return chatMessageRepository.save(chatMessage);
    }

    @Override
    public List<ChatMessageDto> getMessagesByRoomId(String roomId) {
        return chatMessageRepository.findByRoomIdOrderByTimestampAsc(roomId)
                .stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<ChatMessageDto> getMessagesByCommunityId(Long communityId) {
        return chatMessageRepository.findByCommunityIdOrderByTimestampAsc(communityId)
                .stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<ChatMessageDto> getMessagesByUserId(Long userId) {
        return chatMessageRepository.findByUserIdOrderByTimestampDesc(userId)
                .stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private ChatMessageDto convertToDto(ChatMessage chatMessage) {
        return ChatMessageDto.builder()
                .id(chatMessage.getId())
                .roomId(chatMessage.getRoomId())
                .userId(chatMessage.getUserId())
                .username(chatMessage.getUsername())
                .message(chatMessage.getMessage())
                .timestamp(chatMessage.getTimestamp())
                .communityId(chatMessage.getCommunityId())
                .build();
    }
}
