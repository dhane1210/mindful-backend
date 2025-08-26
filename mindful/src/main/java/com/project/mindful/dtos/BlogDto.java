package com.project.mindful.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlogDto {
    private Long id;
    private String title;
    private String content;
    private Long authorId;
    private String authorName;
    private Long communityId;
    private Boolean anonymous;
    private Instant createdAt;
}