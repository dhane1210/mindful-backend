package com.project.mindful.controllers;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.models.User;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;
    private final UserRepository userRepository;

    @PostMapping("/message")
    public ResponseEntity<ChatMessageDto> saveMessage(
            @RequestBody ChatMessageDto chatMessageDto,
            @AuthenticationPrincipal UserDetails userDetails) {

        // Get current user info if not provided
        if (chatMessageDto.getUserId() == null || chatMessageDto.getUsername() == null) {
            User currentUser = userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            if (chatMessageDto.getUserId() == null) {
                chatMessageDto.setUserId(currentUser.getId());
            }
            if (chatMessageDto.getUsername() == null) {
                chatMessageDto.setUsername(currentUser.getUsername());
            }
        }

        return ResponseEntity.ok(convertToDto(chatService.saveMessage(chatMessageDto)));
    }

    @GetMapping("/room/{roomId}")
    public ResponseEntity<List<ChatMessageDto>> getMessagesByRoomId(@PathVariable String roomId) {
        return ResponseEntity.ok(chatService.getMessagesByRoomId(roomId));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<List<ChatMessageDto>> getMessagesByCommunityId(@PathVariable Long communityId) {
        return ResponseEntity.ok(chatService.getMessagesByCommunityId(communityId));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ChatMessageDto>> getMessagesByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(chatService.getMessagesByUserId(userId));
    }

    private ChatMessageDto convertToDto(com.project.mindful.models.ChatMessage chatMessage) {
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