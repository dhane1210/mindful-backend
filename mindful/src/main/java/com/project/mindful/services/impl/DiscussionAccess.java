package com.project.mindful.services.impl;

import com.project.mindful.models.Comment;
import com.project.mindful.models.Post;
import com.project.mindful.repositories.CommentRepository;
import com.project.mindful.repositories.PostRepository;
import com.project.mindful.services.CommunityAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
class DiscussionAccess {
    private final PostRepository posts;
    private final CommentRepository comments;
    private final CommunityAccess communities;

    Post post(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return posts.findById(id).filter(this::live)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    Comment comment(Long id) {
        return comments.findById(id)
                .filter(comment -> !Boolean.TRUE.equals(comment.getIsDeleted()) && live(comment.getPost()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    boolean permits(Post post, Long callerId) {
        return callerId != null && communities.permits(post.getCommunity().getId(), callerId);
    }

    void requireMember(Post post, Long callerId) {
        if (!permits(post, callerId)) {
            throw new ResponseStatusException(callerId == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN);
        }
    }

    private boolean live(Post post) {
        return post != null && !Boolean.TRUE.equals(post.getIsDeleted());
    }
}
