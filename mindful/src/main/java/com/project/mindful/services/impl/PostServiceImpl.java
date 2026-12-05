package com.project.mindful.services.impl;

import com.project.mindful.dtos.PostDto;
import com.project.mindful.enums.Role;
import com.project.mindful.models.Post;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.PostRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.PostService;
import com.project.mindful.services.StorageService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final CommunityRepository communityRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final StorageService storageService; // Added for file storage

    @Override
    public PostDto createPost(PostDto dto, MultipartFile image) {
        Post post = modelMapper.map(dto, Post.class);
        post.setId(null);
        post.setCommunity(communityRepository.findById(dto.getCommunityId())
                .orElseThrow(() -> new RuntimeException("Community not found")));

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        com.project.mindful.models.User author = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        post.setAuthor(author);

        if (image != null && !image.isEmpty()) {
            String imageUrl = storageService.store(image);
            post.setImageUrl(imageUrl);
        }

        Post savedPost = postRepository.save(post);


        PostDto responseDto = modelMapper.map(savedPost, PostDto.class);

        if (savedPost.isAnonymous()) {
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
                .collect(Collectors.toList());
    }

    @Override
    public PostDto getPostById(Long id) {
        return postRepository.findById(id)
                .map(post -> {
                    PostDto dto = modelMapper.map(post, PostDto.class);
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
    public PostDto updatePost(Long id, PostDto dto, MultipartFile image) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        // Check if current user is the author
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long currentUserId = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found")).getId();
        if (!post.getAuthor().getId().equals(currentUserId)) {
            throw new RuntimeException("You can only update your own posts");
        }

        if (dto.getTitle() != null) post.setTitle(dto.getTitle());
        if (dto.getBody() != null) post.setBody(dto.getBody());
        if (dto.isAnonymous() != post.isAnonymous()) post.setAnonymous(dto.isAnonymous());

        if (image != null && !image.isEmpty()) {
            String imageUrl = storageService.store(image);
            post.setImageUrl(imageUrl);
        }

        Post updatedPost = postRepository.save(post);
        PostDto responseDto = modelMapper.map(updatedPost, PostDto.class);

        if (updatedPost.isAnonymous()) {
            responseDto.setAuthorName("Anonymous");
        } else {
            responseDto.setAuthorName(updatedPost.getAuthor().getUsername());
        }

        return responseDto;
    }

    @Override
    public void deletePost(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        // Check if current user is the author
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long currentUserId = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found")).getId();
        if (!post.getAuthor().getId().equals(currentUserId)) {
            throw new RuntimeException("You can only delete your own posts");
        }

        postRepository.deleteById(id);
    }
}
