package com.project.mindful.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessageDto {
    private Long id;
    private Long communityId;
    private Long userId;
    private String username;
    private String content;
    private MessageType type;
    private Instant timestamp;

    public enum MessageType {
        CHAT, JOIN, LEAVE
    }
}