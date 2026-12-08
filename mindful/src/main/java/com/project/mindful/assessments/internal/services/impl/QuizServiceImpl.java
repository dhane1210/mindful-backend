package com.project.mindful.assessments.internal.services.impl;

import com.project.mindful.assessments.internal.dtos.QuizResultDto;
import com.project.mindful.assessments.internal.models.QuizResult;
import com.project.mindful.assessments.internal.repositories.QuizResultRepository;
import com.project.mindful.accounts.AccountLookup;
import com.project.mindful.assessments.internal.services.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
@Service
@RequiredArgsConstructor
public class QuizServiceImpl implements QuizService {

    private final QuizResultRepository quizResultRepository;
    private final AccountLookup accounts;

    @Override
    public void saveQuizResult(QuizResultDto dto) {
        var account = accounts.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        QuizResult result = new QuizResult();
        result.setUserId(account.id());
        result.setScore(dto.getScore());
        result.setSubmittedAt(Instant.now());

        quizResultRepository.save(result);
    }
}
