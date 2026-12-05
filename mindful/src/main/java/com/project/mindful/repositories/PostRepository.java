package com.project.mindful.repositories;

import com.project.mindful.models.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Post p where p.id = :id")
    java.util.Optional<Post> findForImageUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    List<Post> findByImageUrl(String url);
    boolean existsByImageUrl(String url);
    List<Post> findByCommunityId(Long communityId);
}
