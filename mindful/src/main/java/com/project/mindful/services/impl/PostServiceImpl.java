package com.project.mindful.services.impl;

import com.project.mindful.dtos.PostDto;
import com.project.mindful.models.Post;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.PostRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.PostService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final CommunityRepository communityRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    public PostDto createPost(PostDto dto) {
        Post post = modelMapper.map(dto, Post.class);
        post.setCommunity(communityRepository.findById(dto.getCommunityId()).orElseThrow());
        post.setAuthor(userRepository.findById(dto.getAuthorId()).orElseThrow());
        return modelMapper.map(postRepository.save(post), PostDto.class);
    }

    @Override
    public List<PostDto> getPostsByCommunity(Long communityId) {
        return postRepository.findByCommunityId(communityId).stream()
                .map(p -> modelMapper.map(p, PostDto.class))
                .toList();
    }

    @Override
    public PostDto getPostById(Long id) {
        return postRepository.findById(id)
                .map(p -> modelMapper.map(p, PostDto.class))
                .orElseThrow(() -> new RuntimeException("Post not found"));
    }

    @Override
    public void deletePost(Long id) {
        postRepository.deleteById(id);
    }
}

