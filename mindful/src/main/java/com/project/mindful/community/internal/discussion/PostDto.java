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
public class PostDto {
    private Long id;
    private Long communityId;
    private Long authorId;
    private String authorName;
    private String title;
    private String body;
    private boolean anonymous; // Use primitive boolean
    private String imageUrl; // Added for image
    private Instant createdAt;
}
