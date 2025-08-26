package com.project.mindful.controllers;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.services.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/community/{communityId}")
    public ResponseEntity<Void> sendMessage(
            @PathVariable Long communityId,
            @RequestBody ChatMessageDto message,
            Principal principal) {

        // Validate user and community
        // Set user info from principal

        chatService.sendMessageToCommunity(communityId, message);
        return ResponseEntity.ok().build();
    }
}
