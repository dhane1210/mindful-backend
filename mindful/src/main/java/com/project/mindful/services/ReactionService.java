// ReactionService.java - New service
package com.project.mindful.services;

import com.project.mindful.dtos.ReactionDto;
import com.project.mindful.dtos.ReactionStatsDto;
import com.project.mindful.enums.ReactionType;

import java.util.List;

public interface ReactionService {
    ReactionDto addReaction(ReactionDto dto);
    void removeReaction(Long reactionId);
    ReactionStatsDto getReactionStatsForPost(Long postId, Long userId);
    ReactionStatsDto getReactionStatsForComment(Long commentId, Long userId);
    List<ReactionDto> getReactionsForPost(Long postId);
    List<ReactionDto> getReactionsForComment(Long commentId);
}