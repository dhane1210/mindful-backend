// CommentDto.java - Updated for nested comments
package com.project.mindful.community.internal.discussion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentDto {
    private Long id;
    private Long postId;
    private Long authorId;
    private String authorName;
    private String authorAvatar;
    private String body;
    private Long parentCommentId;
    private List<CommentDto> replies;
    private int replyCount;
    private int reactionCount;
    private Instant createdAt;
    private Instant updatedAt;
}