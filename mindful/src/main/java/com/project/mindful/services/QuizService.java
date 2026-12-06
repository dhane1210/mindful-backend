package com.project.mindful.services;

import com.project.mindful.dtos.QuizResultDto;
import com.project.mindful.accounts.internal.enums.MentalState;

import java.util.List;

public interface QuizService {
    void saveQuizResult(QuizResultDto dto);
    MentalState analyzeQuizAnswers(List<String> answers);
}
