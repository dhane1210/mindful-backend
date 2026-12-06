package com.project.mindful.analysis.internal.repositories;

import com.project.mindful.analysis.internal.models.NlpResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NlpResultRepository extends JpaRepository<NlpResult, Long> {
    List<NlpResult> findByUserId(Long userId);
    List<NlpResult> findByUserIdAndCommunityId(Long userId, Long communityId);
    Optional<NlpResult> findByIdAndUserId(Long id, Long userId);
}
