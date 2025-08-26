package com.project.mindful.services;


import com.project.mindful.dtos.NlpResultDto;
import com.project.mindful.models.NlpResult;


import java.util.List;

public interface NlpService {
    NlpResultDto analyzeText(String text, Long sourceId, NlpResult.ContentType contentType,
                             Long userId, Long communityId);
    List<NlpResultDto> getResultsByUser(Long userId);
    List<NlpResultDto> getResultsByCommunity(Long communityId);
    List<NlpResultDto> getResultsByPrediction(String prediction);
    NlpResultDto getResultById(Long id);
}