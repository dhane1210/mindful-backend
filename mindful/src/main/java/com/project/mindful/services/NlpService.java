package com.project.mindful.services;

import com.project.mindful.dtos.AnalyzeRequest;
import com.project.mindful.dtos.NlpResultDto;
import com.project.mindful.accounts.internal.models.User;

import java.util.List;

public interface NlpService {
    NlpResultDto analyzeText(AnalyzeRequest request, User caller);
    List<NlpResultDto> getResultsByUser(long userId, long callerId);
    List<NlpResultDto> getResultsByCommunity(long communityId, long callerId);
    List<NlpResultDto> getResultsByPrediction(String prediction, long callerId);
    NlpResultDto getResultById(long id, long callerId);
}
