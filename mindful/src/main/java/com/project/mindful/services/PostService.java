package com.project.mindful.services;

import com.project.mindful.dtos.PostDto;

import java.util.List;

public interface PostService {
    PostDto createPost(PostDto dto);
    List<PostDto> getPostsByCommunity(Long communityId);
    PostDto getPostById(Long id);
    void deletePost(Long id);

}
