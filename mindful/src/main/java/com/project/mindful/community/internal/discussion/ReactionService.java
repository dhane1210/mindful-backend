// ReactionService.java - New service
package com.project.mindful.community.internal.discussion;

import java.util.List;

public interface ReactionService {
    ReactionDto addReaction(ReactionDto dto, Long callerId);
    void removeReaction(Long reactionId, Long callerId);
    ReactionStatsDto getReactionStatsForPost(Long postId, Long userId);
    ReactionStatsDto getReactionStatsForComment(Long commentId, Long userId);
    List<ReactionDto> getReactionsForPost(Long postId, Long callerId);
    List<ReactionDto> getReactionsForComment(Long commentId, Long callerId);
}