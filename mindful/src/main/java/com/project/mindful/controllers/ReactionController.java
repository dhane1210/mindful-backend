// ReactionController.java - New controller
package com.project.mindful.controllers;

import com.project.mindful.dtos.ReactionDto;
import com.project.mindful.dtos.ReactionStatsDto;
import com.project.mindful.services.ReactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.security.Principal;
import com.project.mindful.services.RequestAccount;

@RestController
@RequestMapping("/api/reactions")
@RequiredArgsConstructor
public class ReactionController {

    private final RequestAccount accounts;
    private final ReactionService reactionService;

    @PostMapping
    public ResponseEntity<ReactionDto> addReaction(@RequestBody ReactionDto dto, Principal principal) {
        return ResponseEntity.ok(reactionService.addReaction(dto, accounts.id(principal)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeReaction(@PathVariable Long id, Principal principal) {
        reactionService.removeReaction(id, accounts.id(principal));
        return ResponseEntity.ok().build();
    }

    @GetMapping("/post/{postId}/stats")
    public ResponseEntity<ReactionStatsDto> getPostReactionStats(
            @PathVariable Long postId,
            Principal principal) {
        return ResponseEntity.ok(reactionService.getReactionStatsForPost(postId, accounts.id(principal)));
    }

    @GetMapping("/comment/{commentId}/stats")
    public ResponseEntity<ReactionStatsDto> getCommentReactionStats(
            @PathVariable Long commentId,
            Principal principal) {
        return ResponseEntity.ok(reactionService.getReactionStatsForComment(commentId, accounts.id(principal)));
    }

    @GetMapping("/post/{postId}")
    public ResponseEntity<List<ReactionDto>> getPostReactions(@PathVariable Long postId, Principal principal) {
        return ResponseEntity.ok(reactionService.getReactionsForPost(postId, accounts.id(principal)));
    }

    @GetMapping("/comment/{commentId}")
    public ResponseEntity<List<ReactionDto>> getCommentReactions(@PathVariable Long commentId, Principal principal) {
        return ResponseEntity.ok(reactionService.getReactionsForComment(commentId, accounts.id(principal)));
    }
}