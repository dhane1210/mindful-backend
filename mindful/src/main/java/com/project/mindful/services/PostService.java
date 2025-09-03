package com.project.mindful.services;

import com.project.mindful.dtos.PostDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface PostService {
    PostDto createPost(PostDto dto, MultipartFile image); // Updated for image
    List<PostDto> getPostsByCommunity(Long communityId);
    PostDto getPostById(Long id);
    PostDto updatePost(Long id, PostDto dto, MultipartFile image); // Added for update
    void deletePost(Long id);

}
