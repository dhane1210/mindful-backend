package com.project.mindful.services.impl;

import com.project.mindful.dtos.QuizResultDto;
import com.project.mindful.accounts.internal.enums.MentalState;
import com.project.mindful.models.QuizResult;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.repositories.QuizResultRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class QuizServiceImpl implements QuizService {

    private final QuizResultRepository quizResultRepository;
    private final UserRepository userRepository;

    @Override
    public void saveQuizResult(QuizResultDto dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        QuizResult result = new QuizResult();
        result.setUser(user);
        result.setScore(dto.getScore());
        result.setSubmittedAt(Instant.now());

        quizResultRepository.save(result);
    }

    @Override
    public MentalState analyzeQuizAnswers(List<String> answers) {
        // Basic placeholder logic — replace with real model later
        int score = answers.size(); // dummy logic
        return score > 5 ? MentalState.STRESS : MentalState.NORMAL;
    }
}
