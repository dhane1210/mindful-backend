package com.project.mindful.community.internal.chat;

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
    private String roomId;
    private Long userId;
    private String username;
    private String message;
    private Instant timestamp;
    private Long communityId;
}