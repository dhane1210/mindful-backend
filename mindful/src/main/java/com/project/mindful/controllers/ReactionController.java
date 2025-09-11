// ReactionController.java - New controller
package com.project.mindful.controllers;

import com.project.mindful.dtos.ReactionDto;
import com.project.mindful.dtos.ReactionStatsDto;
import com.project.mindful.services.ReactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reactions")
@RequiredArgsConstructor
public class ReactionController {

    private final ReactionService reactionService;

    @PostMapping
    public ResponseEntity<ReactionDto> addReaction(@RequestBody ReactionDto dto) {
        return ResponseEntity.ok(reactionService.addReaction(dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeReaction(@PathVariable Long id) {
        reactionService.removeReaction(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/post/{postId}/stats")
    public ResponseEntity<ReactionStatsDto> getPostReactionStats(
            @PathVariable Long postId,
            @RequestParam(required = false) Long userId) {
        return ResponseEntity.ok(reactionService.getReactionStatsForPost(postId, userId));
    }

    @GetMapping("/comment/{commentId}/stats")
    public ResponseEntity<ReactionStatsDto> getCommentReactionStats(
            @PathVariable Long commentId,
            @RequestParam(required = false) Long userId) {
        return ResponseEntity.ok(reactionService.getReactionStatsForComment(commentId, userId));
    }

    @GetMapping("/post/{postId}")
    public ResponseEntity<List<ReactionDto>> getPostReactions(@PathVariable Long postId) {
        return ResponseEntity.ok(reactionService.getReactionsForPost(postId));
    }

    @GetMapping("/comment/{commentId}")
    public ResponseEntity<List<ReactionDto>> getCommentReactions(@PathVariable Long commentId) {
        return ResponseEntity.ok(reactionService.getReactionsForComment(commentId));
    }
}