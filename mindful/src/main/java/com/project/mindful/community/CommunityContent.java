package com.project.mindful.community;

import com.project.mindful.community.internal.discussion.BlogRepository;
import com.project.mindful.community.internal.discussion.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CommunityContent {
    private final PostRepository posts;
    private final BlogRepository blogs;

    public Optional<Source> findPost(long id) {
        return posts.findById(id)
                .filter(post -> !Boolean.TRUE.equals(post.getIsDeleted()))
                .map(post -> new Source(post.getAuthorId(),
                        post.getCommunity() == null ? null : post.getCommunity().getId(), post.getBody()));
    }

    public Optional<Source> findBlog(long id) {
        return blogs.findById(id)
                .map(blog -> new Source(blog.getAuthorId(),
                        blog.getCommunity() == null ? null : blog.getCommunity().getId(), blog.getContent()));
    }

    public record Source(Long authorId, Long communityId, String text) {}
}
