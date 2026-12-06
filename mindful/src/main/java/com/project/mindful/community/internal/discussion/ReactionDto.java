// ReactionDto.java - New DTO for reactions
package com.project.mindful.community.internal.discussion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReactionDto {
    private Long id;
    private ReactionType type;
    private Long userId;
    private String userName;
    private Long postId;
    private Long commentId;
    private Instant createdAt;
}