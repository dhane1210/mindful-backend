package com.project.mindful.community.internal.chat;

import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.accounts.AccountLookup;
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
    private final AccountLookup accounts;

    @PostMapping("/message")
    public ChatMessageDto saveMessage(@RequestBody ChatMessageDto request, Principal principal) {
        return chatService.saveMessage(request, caller(principal));
    }

    @GetMapping("/room/{roomId}")
    public List<ChatMessageDto> getMessagesByRoomId(@PathVariable String roomId, Principal principal) {
        return chatService.getMessagesByRoomId(roomId, caller(principal).id());
    }

    @GetMapping("/community/{communityId}")
    public List<ChatMessageDto> getMessagesByCommunityId(@PathVariable Long communityId, Principal principal) {
        return chatService.getMessagesByCommunityId(communityId, caller(principal).id());
    }

    @GetMapping("/user/{userId}")
    public List<ChatMessageDto> getMessagesByUserId(@PathVariable Long userId, Principal principal) {
        return chatService.getMessagesByUserId(userId, caller(principal).id());
    }

    private Account caller(Principal principal) {
        return accounts.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
