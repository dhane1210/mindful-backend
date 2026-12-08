package com.project.mindful.community.internal.discussion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BlogRepository extends JpaRepository<Blog, Long> {
    List<Blog> findByAuthorId(Long authorId);
    List<Blog> findByCommunityId(Long communityId);
    List<Blog> findByCommunityIdOrderByCreatedAtDesc(Long communityId);
}
