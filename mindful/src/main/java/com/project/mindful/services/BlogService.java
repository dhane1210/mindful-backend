package com.project.mindful.services;

import com.project.mindful.dtos.BlogDto;

import java.util.List;

public interface BlogService {
    BlogDto createBlog(BlogDto dto);
    List<BlogDto> getBlogsByUser(Long userId);
}
