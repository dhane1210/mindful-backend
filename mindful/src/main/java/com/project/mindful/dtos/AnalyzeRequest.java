package com.project.mindful.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.project.mindful.models.NlpResult;

@JsonIgnoreProperties({"text", "userId"})
public record AnalyzeRequest(Long sourceId, NlpResult.ContentType contentType, Long communityId) {
}
