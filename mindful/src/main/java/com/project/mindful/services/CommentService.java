// CommentService.java - Updated for nested comments
package com.project.mindful.services;

import com.project.mindful.dtos.CommentDto;

import java.util.List;

public interface CommentService {
    CommentDto addComment(CommentDto dto);
    CommentDto addReply(Long parentCommentId, CommentDto dto);
    List<CommentDto> getCommentsByPost(Long postId);
    List<CommentDto> getRepliesByComment(Long commentId);
    void deleteComment(Long id);
    CommentDto getComment(Long id);
}