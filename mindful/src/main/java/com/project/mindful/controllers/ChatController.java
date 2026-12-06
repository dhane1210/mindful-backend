package com.project.mindful.controllers;

import com.project.mindful.dtos.ChatMessageDto;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;
    private final UserRepository userRepository;

    @PostMapping("/message")
    public ChatMessageDto saveMessage(@RequestBody ChatMessageDto request, Principal principal) {
        return chatService.saveMessage(request, caller(principal));
    }

    @GetMapping("/room/{roomId}")
    public List<ChatMessageDto> getMessagesByRoomId(@PathVariable String roomId, Principal principal) {
        return chatService.getMessagesByRoomId(roomId, caller(principal).getId());
    }

    @GetMapping("/community/{communityId}")
    public List<ChatMessageDto> getMessagesByCommunityId(@PathVariable Long communityId, Principal principal) {
        return chatService.getMessagesByCommunityId(communityId, caller(principal).getId());
    }

    @GetMapping("/user/{userId}")
    public List<ChatMessageDto> getMessagesByUserId(@PathVariable Long userId, Principal principal) {
        return chatService.getMessagesByUserId(userId, caller(principal).getId());
    }

    private User caller(Principal principal) {
        return userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
