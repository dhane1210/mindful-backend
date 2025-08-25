package com.project.mindful.services.impl;

import com.project.mindful.dtos.PostDto;
import com.project.mindful.models.Post;
import com.project.mindful.models.User;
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
        post.setCommunity(communityRepository.findById(dto.getCommunityId())
                .orElseThrow(() -> new RuntimeException("Community not found")));

        User author = userRepository.findById(dto.getAuthorId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        post.setAuthor(author);

        // Since anonymous is now primitive boolean, it will never be null
        // Default value is handled in the entity definition
        Post savedPost = postRepository.save(post);
        PostDto responseDto = modelMapper.map(savedPost, PostDto.class);

        // Set author name based on anonymous flag
        if (savedPost.isAnonymous()) { // Use isAnonymous() for primitive boolean
            responseDto.setAuthorName("Anonymous");
        } else {
            responseDto.setAuthorName(author.getUsername());
        }

        return responseDto;
    }

    @Override
    public List<PostDto> getPostsByCommunity(Long communityId) {
        return postRepository.findByCommunityId(communityId).stream()
                .map(post -> {
                    PostDto dto = modelMapper.map(post, PostDto.class);

                    // Use isAnonymous() for primitive boolean
                    if (post.isAnonymous()) {
                        dto.setAuthorName("Anonymous");
                    } else {
                        if (post.getAuthor() != null) {
                            dto.setAuthorName(post.getAuthor().getUsername());
                        } else {
                            dto.setAuthorName("Unknown User");
                        }
                    }
                    return dto;
                })
                .toList();
    }

    @Override
    public PostDto getPostById(Long id) {
        return postRepository.findById(id)
                .map(post -> {
                    PostDto dto = modelMapper.map(post, PostDto.class);
                    // Use isAnonymous() for primitive boolean
                    if (post.isAnonymous()) {
                        dto.setAuthorName("Anonymous");
                    } else {
                        if (post.getAuthor() != null) {
                            dto.setAuthorName(post.getAuthor().getUsername());
                        } else {
                            dto.setAuthorName("Unknown User");
                        }
                    }
                    return dto;
                })
                .orElseThrow(() -> new RuntimeException("Post not found"));
    }

    @Override
    public void deletePost(Long id) {
        postRepository.deleteById(id);
    }
}