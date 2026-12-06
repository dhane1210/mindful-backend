// CommentServiceImpl.java - Updated for nested comments
package com.project.mindful.services.impl;

import com.project.mindful.dtos.CommentDto;
import com.project.mindful.models.Comment;
import com.project.mindful.models.Post;
import com.project.mindful.repositories.CommentRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.CommentService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final DiscussionAccess access;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public CommentDto addComment(CommentDto dto, Long callerId) {
        Comment comment = new Comment();
        comment.setBody(dto.getBody());

        Post post = access.post(dto.getPostId());
        access.requireMember(post, callerId);
        comment.setPost(post);
        comment.setAuthor(userRepository.getReferenceById(callerId));

        if (dto.getParentCommentId() != null) {
            Comment parent = access.comment(dto.getParentCommentId());
            if (!parent.getPost().getId().equals(post.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
            comment.setParentComment(parent);
        }

        Comment savedComment = commentRepository.save(comment);
        return convertToDto(savedComment);
    }

    @Override
    @Transactional
    public CommentDto addReply(Long parentCommentId, CommentDto dto, Long callerId) {
        Comment parentComment = access.comment(parentCommentId);

        dto.setParentCommentId(parentCommentId);
        dto.setPostId(parentComment.getPost().getId());

        return addComment(dto, callerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentDto> getCommentsByPost(Long postId, Long callerId) {
        access.requireMember(access.post(postId), callerId);
        List<Comment> topLevelComments = commentRepository.findByPostIdAndParentCommentIsNull(postId);
        return topLevelComments.stream()
                .filter(comment -> !Boolean.TRUE.equals(comment.getIsDeleted()))
                .map(this::convertToDtoWithReplies)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentDto> getRepliesByComment(Long commentId, Long callerId) {
        Comment parent = access.comment(commentId);
        access.requireMember(parent.getPost(), callerId);
        List<Comment> replies = commentRepository.findByParentCommentId(commentId);
        return replies.stream()
                .filter(reply -> sameLivePost(parent, reply))
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteComment(Long id, Long callerId) {
        Comment comment = access.comment(id);

        access.requireMember(comment.getPost(), callerId);
        if (!comment.getAuthor().getId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        // Preserve the reply relationship for the soft-deleted record.
        comment.setIsDeleted(true);
        commentRepository.save(comment);
    }

    @Override
    @Transactional(readOnly = true)
    public CommentDto getComment(Long id, Long callerId) {
        Comment comment = access.comment(id);
        access.requireMember(comment.getPost(), callerId);
        return convertToDtoWithReplies(comment);
    }

    private CommentDto convertToDto(Comment comment) {
        CommentDto dto = modelMapper.map(comment, CommentDto.class);
        dto.setAuthorName(comment.getAuthor().getDisplayUsername());
//        dto.setAuthorAvatar(comment.getAuthor().getAvatarUrl()); // Add avatar URL to User model if needed
        dto.setReplyCount(commentRepository.countByParentCommentId(comment.getId()));
        // You can add reaction count here if needed
        return dto;
    }

    private CommentDto convertToDtoWithReplies(Comment comment) {
        CommentDto dto = convertToDto(comment);

        // Recursively get replies
        List<CommentDto> replies = comment.getReplies().stream()
                .filter(reply -> sameLivePost(comment, reply))
                .map(this::convertToDtoWithReplies)
                .collect(Collectors.toList());

        dto.setReplies(replies);
        return dto;
    }
    private boolean sameLivePost(Comment parent, Comment reply) {
        return !Boolean.TRUE.equals(reply.getIsDeleted())
                && parent.getPost().getId().equals(reply.getPost().getId());
    }
}