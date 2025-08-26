package com.project.mindful.dtos;

import com.project.mindful.models.NlpResult;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyzeRequest {
    private String text;
    private Long sourceId;
    private NlpResult.ContentType contentType;
    private Long userId;
    private Long communityId;
}