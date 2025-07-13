package com.project.mindful.controllers;

import com.project.mindful.dtos.QuizResultDto;
import com.project.mindful.services.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quiz")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;

    @PostMapping("/submit")
    public ResponseEntity<?> submitQuiz(@RequestBody QuizResultDto dto) {
        quizService.saveQuizResult(dto);
        return ResponseEntity.ok("Quiz submitted");
    }
}
