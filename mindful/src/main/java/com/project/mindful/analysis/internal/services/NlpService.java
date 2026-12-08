package com.project.mindful.analysis.internal.services;

import com.project.mindful.analysis.internal.dtos.AnalyzeRequest;
import com.project.mindful.analysis.internal.dtos.NlpResultDto;

import java.util.List;

public interface NlpService {
    NlpResultDto analyzeText(AnalyzeRequest request, long callerId);
    List<NlpResultDto> getResultsByUser(long userId, long callerId);
    List<NlpResultDto> getResultsByCommunity(long communityId, long callerId);
    List<NlpResultDto> getResultsByPrediction(String prediction, long callerId);
    NlpResultDto getResultById(long id, long callerId);
}
