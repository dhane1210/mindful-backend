package com.project.mindful.repositories;

import com.project.mindful.models.NLPResult;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NLPResultRepository extends JpaRepository<NLPResult, Long> {
}
