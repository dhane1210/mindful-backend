package com.project.mindful.services;

import com.project.mindful.dtos.BlogDto;

import java.util.List;

public interface BlogService {
    BlogDto createBlog(BlogDto dto);
    List<BlogDto> getBlogsByUser(Long userId);
    List<BlogDto> getBlogsByCommunity(Long communityId);
    BlogDto getBlogById(Long id);
    void deleteBlog(Long id, Long callerId);
}