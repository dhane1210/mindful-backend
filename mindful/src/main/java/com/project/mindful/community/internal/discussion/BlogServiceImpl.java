package com.project.mindful.community.internal.discussion;

import com.project.mindful.accounts.AccountLookup.Account;
import com.project.mindful.community.internal.membership.Community;
import com.project.mindful.community.internal.membership.CommunityRepository;
import com.project.mindful.accounts.AccountLookup;
import lombok.RequiredArgsConstructor;
import com.project.mindful.community.CommunityQueries;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BlogServiceImpl implements BlogService {

    private final BlogRepository blogRepository;
    private final AccountLookup accounts;
    private final CommunityRepository communityRepository;
    private final ModelMapper modelMapper;
    private final CommunityQueries communityAccess;

    @Override
    public BlogDto createBlog(BlogDto dto) {
        Blog blog = modelMapper.map(dto, Blog.class);
        blog.setId(null);

        Account author = accounts.findById(dto.getAuthorId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        blog.setAuthorId(author.id());

        if (dto.getCommunityId() != null) {
            Community community = communityRepository.findById(dto.getCommunityId())
                    .orElseThrow(() -> new RuntimeException("Community not found"));
            if (!communityAccess.permits(community.getId(), author.id())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            blog.setCommunity(community);
        }

        Blog savedBlog = blogRepository.save(blog);
        BlogDto responseDto = modelMapper.map(savedBlog, BlogDto.class);

        // Set author name (handle anonymous)
        if (savedBlog.getAnonymous() != null && savedBlog.getAnonymous()) {
            responseDto.setAuthorName("Anonymous");
            responseDto.setAuthorId(null);
        } else {
            responseDto.setAuthorName(author.displayName());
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
                    } else if (blog.getAuthorId() != null) {
                        dto.setAuthorName(accounts.findById(blog.getAuthorId()).orElseThrow().displayName());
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
                    } else if (blog.getAuthorId() != null) {
                        dto.setAuthorName(accounts.findById(blog.getAuthorId()).orElseThrow().displayName());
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
                    } else if (blog.getAuthorId() != null) {
                        dto.setAuthorName(accounts.findById(blog.getAuthorId()).orElseThrow().displayName());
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
        if (blog.getAuthorId() == null || !blog.getAuthorId().equals(callerId)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
        blogRepository.delete(blog);
    }
}
