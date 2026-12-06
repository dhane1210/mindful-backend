package com.project.mindful.services.impl;

import com.project.mindful.dtos.BlogDto;
import com.project.mindful.models.Blog;
import com.project.mindful.models.Community;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.repositories.BlogRepository;
import com.project.mindful.repositories.CommunityRepository;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.BlogService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BlogServiceImpl implements BlogService {

    private final BlogRepository blogRepository;
    private final UserRepository userRepository;
    private final CommunityRepository communityRepository;
    private final ModelMapper modelMapper;

    @Override
    public BlogDto createBlog(BlogDto dto) {
        Blog blog = modelMapper.map(dto, Blog.class);
        blog.setId(null);

        User author = userRepository.findById(dto.getAuthorId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        blog.setAuthor(author);

        if (dto.getCommunityId() != null) {
            Community community = communityRepository.findById(dto.getCommunityId())
                    .orElseThrow(() -> new RuntimeException("Community not found"));
            blog.setCommunity(community);
        }

        Blog savedBlog = blogRepository.save(blog);
        BlogDto responseDto = modelMapper.map(savedBlog, BlogDto.class);

        // Set author name (handle anonymous)
        if (savedBlog.getAnonymous() != null && savedBlog.getAnonymous()) {
            responseDto.setAuthorName("Anonymous");
            responseDto.setAuthorId(null);
        } else {
            responseDto.setAuthorName(author.getDisplayUsername());
        }

        return responseDto;
    }

    @Override
    public List<BlogDto> getBlogsByUser(Long userId) {
        return blogRepository.findByAuthorId(userId).stream()
                .map(blog -> {
                    BlogDto dto = modelMapper.map(blog, BlogDto.class);
                    if (blog.getAnonymous() != null && blog.getAnonymous()) {
                        dto.setAuthorName("Anonymous");
                        dto.setAuthorId(null);
                    } else if (blog.getAuthor() != null) {
                        dto.setAuthorName(blog.getAuthor().getDisplayUsername());
                    }
                    if (blog.getCommunity() != null) {
                        dto.setCommunityId(blog.getCommunity().getId());
                    }
                    return dto;
                })
                .toList();
    }

    @Override
    public List<BlogDto> getBlogsByCommunity(Long communityId) {
        return blogRepository.findByCommunityId(communityId).stream()
                .map(blog -> {
                    BlogDto dto = modelMapper.map(blog, BlogDto.class);
                    if (blog.getAnonymous() != null && blog.getAnonymous()) {
                        dto.setAuthorName("Anonymous");
                        dto.setAuthorId(null);
                    } else if (blog.getAuthor() != null) {
                        dto.setAuthorName(blog.getAuthor().getDisplayUsername());
                    }
                    if (blog.getCommunity() != null) {
                        dto.setCommunityId(blog.getCommunity().getId());
                    }
                    return dto;
                })
                .toList();
    }

    @Override
    public BlogDto getBlogById(Long id) {
        return blogRepository.findById(id)
                .map(blog -> {
                    BlogDto dto = modelMapper.map(blog, BlogDto.class);
                    if (blog.getAnonymous() != null && blog.getAnonymous()) {
                        dto.setAuthorName("Anonymous");
                        dto.setAuthorId(null);
                    } else if (blog.getAuthor() != null) {
                        dto.setAuthorName(blog.getAuthor().getDisplayUsername());
                    }
                    if (blog.getCommunity() != null) {
                        dto.setCommunityId(blog.getCommunity().getId());
                    }
                    return dto;
                })
                .orElseThrow(() -> new RuntimeException("Blog not found"));
    }

    @Override
    public void deleteBlog(Long id, Long callerId) {
        Blog blog = blogRepository.findById(id).orElseThrow(() ->
                new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        if (blog.getAuthor() == null || !blog.getAuthor().getId().equals(callerId)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
        blogRepository.delete(blog);
    }
}
