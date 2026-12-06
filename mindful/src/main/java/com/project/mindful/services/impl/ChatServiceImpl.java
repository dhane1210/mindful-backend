package com.project.mindful.services.impl;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.models.ChatMessage;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.repositories.ChatMessageRepository;
import com.project.mindful.services.ChatService;
import com.project.mindful.services.CommunityAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {
    private static final Pattern ROOM_KEY = Pattern.compile("community-([1-9][0-9]{0,18})");

    private final ChatMessageRepository chatMessageRepository;
    private final CommunityAccess communityAccess;

    @Override
    public ChatMessageDto saveMessage(ChatMessageDto request, User sender) {
        long communityId = parseRoom(request.getRoomId());
        String message = request.getMessage();
        if ((request.getCommunityId() != null && request.getCommunityId() != communityId)
                || message == null || message.isBlank() || message.codePointCount(0, message.length()) > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        requireAccess(communityId, sender.getId());
        ChatMessage saved = chatMessageRepository.save(ChatMessage.builder()
                .roomId(roomKey(communityId))
                .communityId(communityId)
                .userId(sender.getId())
                .username(sender.getDisplayUsername())
                .message(message)
                .timestamp(Instant.now())
                .build());
        return convertToDto(saved);
    }

    @Override
    public List<ChatMessageDto> getMessagesByRoomId(String roomId, long callerId) {
        return getMessagesByCommunityId(parseRoom(roomId), callerId);
    }

    @Override
    public List<ChatMessageDto> getMessagesByCommunityId(long communityId, long callerId) {
        requireAccess(communityId, callerId);
        String roomId = roomKey(communityId);
        return chatMessageRepository.findByCommunityIdAndRoomIdOrderByTimestampAsc(communityId, roomId)
                .stream()
                .filter(message -> roomId.equals(message.getRoomId()))
                .map(this::convertToDto)
                .toList();
    }

    @Override
    public List<ChatMessageDto> getMessagesByUserId(long userId, long callerId) {
        if (userId != callerId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Map<Long, Boolean> visibleCommunities = new HashMap<>();
        return chatMessageRepository.findByUserIdOrderByTimestampDesc(callerId).stream()
                .filter(message -> message.getCommunityId() != null && message.getCommunityId() > 0
                        && roomKey(message.getCommunityId()).equals(message.getRoomId()))
                .filter(message -> visibleCommunities.computeIfAbsent(message.getCommunityId(),
                        communityId -> communityAccess.permits(communityId, callerId)))
                .map(this::convertToDto)
                .toList();
    }

    private void requireAccess(long communityId, long callerId) {
        if (communityId <= 0 || !communityAccess.permits(communityId, callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private static long parseRoom(String roomId) {
        var match = ROOM_KEY.matcher(roomId == null ? "" : roomId);
        if (match.matches()) {
            try {
                return Long.parseLong(match.group(1));
            } catch (NumberFormatException ignored) {
                // The key exceeds the supported community ID range.
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    private static String roomKey(long communityId) {
        return "community-" + communityId;
    }

    private ChatMessageDto convertToDto(ChatMessage message) {
        return ChatMessageDto.builder()
                .id(message.getId())
                .roomId(message.getRoomId())
                .communityId(message.getCommunityId())
                .userId(message.getUserId())
                .username(message.getUsername())
                .message(message.getMessage())
                .timestamp(message.getTimestamp())
                .build();
    }
}
