package com.project.mindful.assessments.internal.services;

import com.project.mindful.assessments.internal.dtos.QuizResultDto;
import com.project.mindful.accounts.MentalState;

import java.util.List;

public interface QuizService {
    void saveQuizResult(QuizResultDto dto);
    MentalState analyzeQuizAnswers(List<String> answers);
}
