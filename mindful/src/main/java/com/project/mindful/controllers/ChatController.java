package com.project.mindful.controllers;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.services.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @GetMapping("/{roomId}/history")
    public ResponseEntity<List<ChatMessageDto>> getChatHistory(@PathVariable String roomId) {
        return ResponseEntity.ok(chatService.getChatHistory(roomId));
    }

    @GetMapping("/{roomId}/recent")
    public ResponseEntity<List<ChatMessageDto>> getRecentMessages(
            @PathVariable String roomId,
            @RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(chatService.getRecentMessages(roomId, limit));
    }

    @GetMapping("/{roomId}/active-users")
    public ResponseEntity<Long> getActiveUsersCount(@PathVariable String roomId) {
        return ResponseEntity.ok(chatService.getActiveUsersCount(roomId));
    }

    @DeleteMapping("/message/{messageId}")
    public ResponseEntity<Void> deleteMessage(@PathVariable Long messageId) {
        chatService.deleteMessage(messageId);
        return ResponseEntity.noContent().build();
    }
}