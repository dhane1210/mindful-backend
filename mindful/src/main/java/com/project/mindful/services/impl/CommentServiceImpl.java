package com.project.mindful.services.impl;

import com.project.mindful.dtos.CommentDto;
import com.project.mindful.models.Comment;
import com.project.mindful.repositories.CommentRepository;
import com.project.mindful.repositories.PostRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.CommentService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    public CommentDto addComment(CommentDto dto) {
        Comment comment = modelMapper.map(dto, Comment.class);
        comment.setPost(postRepository.findById(dto.getPostId()).orElseThrow());
        comment.setAuthor(userRepository.findById(dto.getAuthorId()).orElseThrow());
        return modelMapper.map(commentRepository.save(comment), CommentDto.class);
    }

    @Override
    public List<CommentDto> getCommentsByPost(Long postId) {
        return commentRepository.findByPostId(postId).stream()
                .map(c -> modelMapper.map(c, CommentDto.class))
                .toList();
    }

    @Override
    public void deleteComment(Long id) {
        commentRepository.deleteById(id);
    }
}
