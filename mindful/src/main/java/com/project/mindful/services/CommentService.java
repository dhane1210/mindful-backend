package com.project.mindful.services;

import com.project.mindful.dtos.CommentDto;

import java.util.List;

public interface CommentService {
    CommentDto addComment(CommentDto dto);
    List<CommentDto> getCommentsByPost(Long postId);
    void deleteComment(Long id);
}
