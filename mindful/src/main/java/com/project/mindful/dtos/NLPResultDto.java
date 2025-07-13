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
public class NLPResultDto {
    private Long userId;
    private String sourceType; // post, comment
    private Long sourceId;
    private String detectedCondition;
    private Instant analyzedAt;
}
