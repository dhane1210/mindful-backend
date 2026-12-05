// CommentService.java - Updated for nested comments
package com.project.mindful.services;

import com.project.mindful.dtos.CommentDto;

import java.util.List;

public interface CommentService {
    CommentDto addComment(CommentDto dto, Long callerId);
    CommentDto addReply(Long parentCommentId, CommentDto dto, Long callerId);
    List<CommentDto> getCommentsByPost(Long postId, Long callerId);
    List<CommentDto> getRepliesByComment(Long commentId, Long callerId);
    void deleteComment(Long id, Long callerId);
    CommentDto getComment(Long id, Long callerId);
}