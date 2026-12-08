package com.project.mindful.assessments.internal.repositories;

import com.project.mindful.assessments.internal.models.QuizResult;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizResultRepository extends JpaRepository<QuizResult, Long> {
}
