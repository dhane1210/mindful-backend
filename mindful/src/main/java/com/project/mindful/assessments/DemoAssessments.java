package com.project.mindful.assessments;

import com.project.mindful.assessments.internal.models.QuizResult;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "mindful.demo.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DemoAssessments {
    private final EntityManager entities;

    public void seedResult(Long userId, int score) {
        var result = new QuizResult();
        result.setUserId(userId);
        result.setScore(score);
        result.setSubmittedAt(Instant.now());
        entities.persist(result);
    }
}
