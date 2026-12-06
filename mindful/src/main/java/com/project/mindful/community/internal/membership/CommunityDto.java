package com.project.mindful.community.internal.membership;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommunityDto {
    private Long id;
    private String name;
    private String description;
    private String topicTag;
    private Long createdBy;
    private Instant createdAt;
}
