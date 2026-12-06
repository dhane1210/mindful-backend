package com.project.mindful.services.impl;

import com.project.mindful.dtos.PostDto;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.models.Post;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.repositories.PostRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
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
    private final com.project.mindful.services.CommunityAccess communityAccess;
    private final org.springframework.transaction.PlatformTransactionManager transactions;
    private final StorageService storageService; // Added for file storage

    @Override
    @org.springframework.transaction.annotation.Transactional
    public PostDto createPost(PostDto dto, MultipartFile image) {
        Post post = modelMapper.map(dto, Post.class);
        post.setId(null);
        post.setCommunity(communityRepository.findById(dto.getCommunityId())
                .orElseThrow(() -> new RuntimeException("Community not found")));

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        com.project.mindful.accounts.internal.models.User author = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        post.setAuthor(author);
        post.setImageUrl(null);
        requireCommunityAccess(post, author.getId());

        if (image != null && !image.isEmpty()) {
            String imageUrl = stageImage(image, post.getImageUrl());
            post.setImageUrl(imageUrl);
        }

        Post savedPost = postRepository.saveAndFlush(post);


        PostDto responseDto = modelMapper.map(savedPost, PostDto.class);

        if (savedPost.isAnonymous()) {
            responseDto.setAuthorName("Anonymous");
            responseDto.setAuthorId(null);
        } else {
            responseDto.setAuthorName(author.getDisplayUsername());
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
                        dto.setAuthorId(null);
                    } else {
                        if (post.getAuthor() != null) {
                            dto.setAuthorName(post.getAuthor().getDisplayUsername());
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
                        dto.setAuthorId(null);
                    } else {
                        if (post.getAuthor() != null) {
                            dto.setAuthorName(post.getAuthor().getDisplayUsername());
                        } else {
                            dto.setAuthorName("Unknown User");
                        }
                    }
                    return dto;
                })
                .orElseThrow(() -> new RuntimeException("Post not found"));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public PostDto updatePost(Long id, PostDto dto, MultipartFile image) {
        Post post = postRepository.findForImageUpdate(id)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        // Check if current user is the author
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long currentUserId = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found")).getId();
        if (!post.getAuthor().getId().equals(currentUserId)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }

        requireCommunityAccess(post, currentUserId);
        if (dto.getTitle() != null) post.setTitle(dto.getTitle());
        if (dto.getBody() != null) post.setBody(dto.getBody());
        if (dto.isAnonymous() != post.isAnonymous()) post.setAnonymous(dto.isAnonymous());

        if (image != null && !image.isEmpty()) {
            String imageUrl = stageImage(image, post.getImageUrl());
            post.setImageUrl(imageUrl);
        }

        Post updatedPost = postRepository.saveAndFlush(post);
        PostDto responseDto = modelMapper.map(updatedPost, PostDto.class);

        if (updatedPost.isAnonymous()) {
            responseDto.setAuthorName("Anonymous");
            responseDto.setAuthorId(null);
        } else {
            responseDto.setAuthorName(updatedPost.getAuthor().getDisplayUsername());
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
    private void requireCommunityAccess(Post post, Long userId) {
        if (!communityAccess.permits(post.getCommunity().getId(), userId)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
    }

    private String stageImage(MultipartFile image, String previous) {
        String staged = storageService.store(image);
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            storageService.removeManaged(staged);
                        }
                    }

                    @Override
                    public void afterCommit() {
                        if (storageService.isManaged(previous)) {
                            var read = new org.springframework.transaction.support.TransactionTemplate(transactions);
                            read.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                            try {
                                if (Boolean.FALSE.equals(read.execute(ignored -> postRepository.existsByImageUrl(previous)))) {
                                    storageService.removeManaged(previous);
                                }
                            } catch (RuntimeException ex) {
                                org.slf4j.LoggerFactory.getLogger(PostServiceImpl.class)
                                        .warn("Could not verify whether the previous image is still referenced");
                            }
                        }
                    }
                });
        return staged;
    }
}
