// ReactionStatsDto.java - For reaction statistics
package com.project.mindful.community.internal.discussion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReactionStatsDto {
    private Map<String, Integer> reactionCounts;
    private int totalReactions;
    private String userReaction; // Current user's reaction type
}