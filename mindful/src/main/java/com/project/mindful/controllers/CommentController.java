// CommentController.java - Updated for nested comments
package com.project.mindful.controllers;

import com.project.mindful.dtos.CommentDto;
import com.project.mindful.services.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.security.Principal;
import com.project.mindful.accounts.RequestAccount;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final RequestAccount accounts;
    private final CommentService commentService;

    @PostMapping
    public ResponseEntity<CommentDto> addComment(@RequestBody CommentDto dto, Principal principal) {
        return ResponseEntity.ok(commentService.addComment(dto, accounts.id(principal)));
    }

    @PostMapping("/{parentCommentId}/reply")
    public ResponseEntity<CommentDto> addReply(
            @PathVariable Long parentCommentId,
            @RequestBody CommentDto dto, Principal principal) {
        return ResponseEntity.ok(commentService.addReply(parentCommentId, dto, accounts.id(principal)));
    }

    @GetMapping("/post/{postId}")
    public ResponseEntity<List<CommentDto>> getComments(@PathVariable Long postId, Principal principal) {
        return ResponseEntity.ok(commentService.getCommentsByPost(postId, accounts.id(principal)));
    }

    @GetMapping("/{commentId}/replies")
    public ResponseEntity<List<CommentDto>> getReplies(@PathVariable Long commentId, Principal principal) {
        return ResponseEntity.ok(commentService.getRepliesByComment(commentId, accounts.id(principal)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommentDto> getComment(@PathVariable Long id, Principal principal) {
        return ResponseEntity.ok(commentService.getComment(id, accounts.id(principal)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long id, Principal principal) {
        commentService.deleteComment(id, accounts.id(principal));
        return ResponseEntity.ok().build();
    }
}