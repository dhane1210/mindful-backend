package com.project.mindful.services.impl;

import com.project.mindful.dtos.BlogDto;
import com.project.mindful.models.Blog;
import com.project.mindful.models.User;
import com.project.mindful.repositories.BlogRepository;
import com.project.mindful.repositories.UserRepository;
import com.project.mindful.services.BlogService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BlogServiceImpl implements BlogService {

    private final BlogRepository blogRepo;
    private final UserRepository userRepo;
    private final ModelMapper mapper;

    @Override
    public BlogDto createBlog(BlogDto dto) {
        User user = userRepo.findById(dto.getAuthorId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        Blog blog = new Blog();
        blog.setTitle(dto.getTitle());
        blog.setContent(dto.getContent());
        blog.setAuthor(user);
        Blog saved = blogRepo.save(blog);
        return mapper.map(saved, BlogDto.class);
    }

    @Override
    public List<BlogDto> getBlogsByUser(Long userId) {
        return blogRepo.findByAuthorId(userId)
                .stream().map(blog -> mapper.map(blog, BlogDto.class))
                .toList();
    }
}
