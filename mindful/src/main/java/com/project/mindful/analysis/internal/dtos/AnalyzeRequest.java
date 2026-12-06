package com.project.mindful.analysis.internal.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.project.mindful.analysis.internal.models.NlpResult;

@JsonIgnoreProperties({"text", "userId"})
public record AnalyzeRequest(Long sourceId, NlpResult.ContentType contentType, Long communityId) {
}
