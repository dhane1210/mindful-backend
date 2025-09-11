// CommentServiceImpl.java - Updated for nested comments
package com.project.mindful.services.impl;

import com.project.mindful.dtos.CommentDto;
import com.project.mindful.models.Comment;
import com.project.mindful.models.Post;
import com.project.mindful.models.User;
import com.project.mindful.repositories.CommentRepository;
import com.project.mindful.repositories.PostRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.CommentService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public CommentDto addComment(CommentDto dto) {
        Comment comment = new Comment();
        comment.setBody(dto.getBody());

        Post post = postRepository.findById(dto.getPostId())
                .orElseThrow(() -> new RuntimeException("Post not found"));
        comment.setPost(post);

        User author = userRepository.findById(dto.getAuthorId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        comment.setAuthor(author);

        // Handle nested comments
        if (dto.getParentCommentId() != null) {
            Comment parentComment = commentRepository.findById(dto.getParentCommentId())
                    .orElseThrow(() -> new RuntimeException("Parent comment not found"));
            comment.setParentComment(parentComment);
        }

        Comment savedComment = commentRepository.save(comment);
        return convertToDto(savedComment);
    }

    @Override
    @Transactional
    public CommentDto addReply(Long parentCommentId, CommentDto dto) {
        Comment parentComment = commentRepository.findById(parentCommentId)
                .orElseThrow(() -> new RuntimeException("Parent comment not found"));

        dto.setParentCommentId(parentCommentId);
        dto.setPostId(parentComment.getPost().getId());

        return addComment(dto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentDto> getCommentsByPost(Long postId) {
        // Get top-level comments (no parent)
        List<Comment> topLevelComments = commentRepository.findByPostIdAndParentCommentIsNull(postId);
        return topLevelComments.stream()
                .map(this::convertToDtoWithReplies)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentDto> getRepliesByComment(Long commentId) {
        List<Comment> replies = commentRepository.findByParentCommentId(commentId);
        return replies.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteComment(Long id) {
        Comment comment = commentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        // Soft delete - mark as deleted instead of actually deleting
        comment.setIsDeleted(true);
        commentRepository.save(comment);
    }

    @Override
    @Transactional(readOnly = true)
    public CommentDto getComment(Long id) {
        Comment comment = commentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Comment not found"));
        return convertToDtoWithReplies(comment);
    }

    private CommentDto convertToDto(Comment comment) {
        CommentDto dto = modelMapper.map(comment, CommentDto.class);
        dto.setAuthorName(comment.getAuthor().getUsername());
//        dto.setAuthorAvatar(comment.getAuthor().getAvatarUrl()); // Add avatar URL to User model if needed
        dto.setReplyCount(commentRepository.countByParentCommentId(comment.getId()));
        // You can add reaction count here if needed
        return dto;
    }

    private CommentDto convertToDtoWithReplies(Comment comment) {
        CommentDto dto = convertToDto(comment);

        // Recursively get replies
        List<CommentDto> replies = comment.getReplies().stream()
                .map(this::convertToDtoWithReplies)
                .collect(Collectors.toList());

        dto.setReplies(replies);
        return dto;
    }
}