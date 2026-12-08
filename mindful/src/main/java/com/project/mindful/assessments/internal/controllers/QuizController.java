package com.project.mindful.assessments.internal.controllers;

import com.project.mindful.assessments.internal.dtos.QuizResultDto;
import com.project.mindful.assessments.internal.services.QuizService;
import com.project.mindful.accounts.RequestAccount;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;

@RestController
@RequestMapping("/api/quiz")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;
    private final RequestAccount requestAccount;

    @PostMapping("/submit")
    public ResponseEntity<?> submitQuiz(@RequestBody QuizResultDto dto, Principal principal) {
        Long callerId = requestAccount.id(principal);
        if (callerId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!callerId.equals(dto.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        quizService.saveQuizResult(dto);
        return ResponseEntity.ok("Quiz submitted");
    }
}
