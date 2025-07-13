package com.project.mindful.services.impl;

import com.project.mindful.dtos.NLPResultDto;
import com.project.mindful.enums.MentalState;
import com.project.mindful.models.NLPResult;
import com.project.mindful.models.User;
import com.project.mindful.repositories.NLPResultRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.NLPService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NLPServiceImpl implements NLPService {

    private final NLPResultRepository nlpResultRepository;
    private final UserRepository userRepository;

    @Override
    public void savePrediction(NLPResultDto dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        NLPResult result = new NLPResult();
        result.setUser(user);
        result.setSourceType(dto.getSourceType());
        result.setSourceId(dto.getSourceId());
        result.setDetectedCondition(dto.getDetectedCondition());
        result.setAnalyzedAt(Instant.now());

        nlpResultRepository.save(result);
    }

    @Override
    public MentalState predictConditionFromText(String text) {
        // Stubbed logic for now
        return MentalState.NORMAL;
    }
}
