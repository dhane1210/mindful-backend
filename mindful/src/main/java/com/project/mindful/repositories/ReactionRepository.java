// ReactionRepository.java - New repository
package com.project.mindful.repositories;

import com.project.mindful.enums.ReactionType;
import com.project.mindful.models.Reaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReactionRepository extends JpaRepository<Reaction, Long> {
    Optional<Reaction> findByPostIdAndUserId(Long postId, Long userId);
    Optional<Reaction> findByCommentIdAndUserId(Long commentId, Long userId);
    List<Reaction> findByPostId(Long postId);
    List<Reaction> findByCommentId(Long commentId);
    int countByPostId(Long postId);
    int countByCommentId(Long commentId);

    @Query("SELECT r.type, COUNT(r) FROM Reaction r WHERE r.post.id = :postId GROUP BY r.type")
    List<Object[]> countReactionsByTypeForPost(@Param("postId") Long postId);

    @Query("SELECT r.type, COUNT(r) FROM Reaction r WHERE r.comment.id = :commentId GROUP BY r.type")
    List<Object[]> countReactionsByTypeForComment(@Param("commentId") Long commentId);

    boolean existsByPostIdAndUserId(Long postId, Long userId);
    boolean existsByCommentIdAndUserId(Long commentId, Long userId);
}