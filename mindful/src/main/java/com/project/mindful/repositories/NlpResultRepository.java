package com.project.mindful.repositories;

import com.project.mindful.models.NlpResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NlpResultRepository extends JpaRepository<NlpResult, Long> {
    List<NlpResult> findByUserId(Long userId);
    List<NlpResult> findByCommunityId(Long communityId);
    List<NlpResult> findByContentType(NlpResult.ContentType contentType);
    List<NlpResult> findByPrediction(String prediction);
    List<NlpResult> findByCommunityIdIn(List<Long> communityIds);
}