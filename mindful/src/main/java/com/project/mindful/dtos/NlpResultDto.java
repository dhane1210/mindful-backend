package com.project.mindful.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.project.mindful.models.NlpResult;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NlpResultDto {
    private Long id;
    private Long sourceId;
    private NlpResult.ContentType contentType;
    private Long userId;
    private Long communityId;
    private String analyzedText;
    private String prediction;
    private Double confidenceScore;
    private Instant createdAt;
}
